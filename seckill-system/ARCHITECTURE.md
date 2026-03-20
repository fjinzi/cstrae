# 高并发秒杀系统架构设计文档

## 一、系统概述

### 1.1 技术栈
- **后端**: Java 17 + Spring Boot 3.2.0 + MyBatis-Plus 3.5.5
- **中间件**: Redis 6.2.12 + Redisson 3.24.3
- **数据库**: MySQL 8.0.32
- **连接池**: Druid 1.2.20

### 1.2 核心设计原则

#### 1.2.1 缓存预热
- 秒杀开始前将商品库存加载到 Redis
- 定时任务每5分钟刷新缓存
- 缓存有效期2小时

#### 1.2.2 分布式锁扣减
- 利用 Redisson 可重入锁保证原子性
- 实现库存预扣减和"一人一单"校验
- 锁粒度: UserID + ProductID

#### 1.2.3 兜底保护
- 数据库层面增加乐观锁更新
- Redis + 数据库双重校验
- 唯一索引防止重复购买

---

## 二、实体类设计

### 2.1 SeckillProduct (秒杀商品表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 商品ID，主键自增 |
| product_name | VARCHAR(200) | 商品名称，展示用 |
| product_description | VARCHAR(500) | 商品描述 |
| product_image | VARCHAR(500) | 商品图片URL |
| original_price | DECIMAL(10,2) | 原价 |
| seckill_price | DECIMAL(10,2) | 秒杀价 |
| stock_count | INT | 当前库存 |
| total_stock | INT | 总库存（初始库存）|
| start_time | DATETIME | 秒杀开始时间 |
| end_time | DATETIME | 秒杀结束时间 |
| status | TINYINT | 状态: 0-下架 1-上架 |
| version | INT | 乐观锁版本号 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |
| deleted | TINYINT | 逻辑删除标志 |

**关键字段作用**:
- `stock_count`: 实时库存，秒杀时扣减此字段
- `version`: 乐观锁版本号，防止并发更新导致超卖
- `start_time/end_time`: 控制秒杀活动时间窗口

### 2.2 SeckillOrder (秒杀订单表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 订单ID，主键自增 |
| order_no | VARCHAR(64) | 订单编号，唯一索引 |
| user_id | BIGINT | 用户ID |
| product_id | BIGINT | 商品ID |
| product_name | VARCHAR(200) | 商品名称（冗余）|
| seckill_price | DECIMAL(10,2) | 秒杀价格 |
| quantity | INT | 购买数量 |
| total_amount | DECIMAL(10,2) | 订单总金额 |
| status | TINYINT | 订单状态 |
| create_time | DATETIME | 创建时间 |
| pay_time | DATETIME | 支付时间 |
| deleted | TINYINT | 逻辑删除 |

**索引设计**:
- `uk_user_product`: 联合唯一索引，防止重复购买
- `idx_order_no`: 订单号查询
- `idx_create_time`: 时间范围查询

### 2.3 UserPurchaseRecord (用户购买记录表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 记录ID |
| user_id | BIGINT | 用户ID |
| product_id | BIGINT | 商品ID |
| order_id | BIGINT | 订单ID |
| create_time | DATETIME | 创建时间 |

**作用**: 作为数据库层面的兜底，快速判断用户是否已购买

---

## 三、Redisson 分布式锁策略

### 3.1 锁的粒度设计

```
锁Key格式: seckill:lock:{productId}:{userId}
示例: seckill:lock:1:10001
```

**设计理由**:
1. **细粒度**: 基于用户+商品，不同用户、不同商品之间互不影响
2. **防重**: 同一用户对同一商品的请求串行化，防止重复提交
3. **性能**: 避免全局锁导致的性能瓶颈

### 3.2 锁超时与看门狗机制

```java
// 尝试获取锁
isLocked = lock.tryLock(LOCK_WAIT_TIME, LOCK_LEASE_TIME, TimeUnit.SECONDS);

// 参数说明:
// waitTime = 3秒: 等待锁的最大时间，超时放弃
// leaseTime = -1: 启用Redisson看门狗自动续期
```

**看门狗机制**:
- 当 `leaseTime = -1` 时，Redisson自动启用看门狗
- 看门狗每隔 `lockWatchdogTimeout / 3` (默认10秒) 检查一次
- 如果业务未完成，自动续期锁的持有时间
- 防止业务执行时间长导致锁提前释放

### 3.3 避免死锁

```java
try {
    isLocked = lock.tryLock(LOCK_WAIT_TIME, LOCK_LEASE_TIME, TimeUnit.SECONDS);
    if (!isLocked) {
        return SeckillResult.fail("操作过于频繁");
    }
    // 执行业务逻辑
} finally {
    // 确保锁释放
    if (isLocked && lock.isHeldByCurrentThread()) {
        lock.unlock();
    }
}
```

**死锁防护措施**:
1. **try-finally**: 确保锁在finally中释放
2. **isHeldByCurrentThread**: 只有持有锁的线程才能释放
3. **超时放弃**: 获取锁超时后放弃，不无限等待

### 3.4 核心秒杀流程（原子操作）

```
┌─────────────────────────────────────────────────────────────┐
│  1. 获取分布式锁 (seckill:lock:{productId}:{userId})        │
│     └── 等待3秒，启用看门狗自动续期                          │
├─────────────────────────────────────────────────────────────┤
│  2. 检查用户是否已购买（Redis + 数据库双重检查）              │
│     ├── 检查 Redis: seckill:purchased:{productId}:{userId}  │
│     └── 检查数据库: user_purchase_record 表                 │
├─────────────────────────────────────────────────────────────┤
│  3. 扣减库存（Redis原子操作）                                │
│     └── DECR seckill:stock:{productId}                      │
├─────────────────────────────────────────────────────────────┤
│  4. 创建订单（数据库插入）                                    │
│     └── 生成唯一订单号，插入 seckill_order 表               │
├─────────────────────────────────────────────────────────────┤
│  5. 记录用户购买标识                                         │
│     ├── Redis: SET seckill:purchased:{productId}:{userId} 1 │
│     └── 数据库: 插入 user_purchase_record 表                │
├─────────────────────────────────────────────────────────────┤
│  6. 异步更新数据库库存（乐观锁）                              │
│     └── UPDATE ... WHERE version = #{version}               │
├─────────────────────────────────────────────────────────────┤
│  7. 释放分布式锁                                             │
└─────────────────────────────────────────────────────────────┘
```

---

## 四、Controller 接口

### 4.1 执行秒杀

```
POST /api/seckill/execute/{productId}
Content-Type: application/json

Request Body:
{
    "userId": 10001,
    "productId": 1
}

Response:
{
    "success": true,
    "code": 200,
    "message": "秒杀成功",
    "orderNo": "SK202603201000010001A1B2"
}
```

### 4.2 获取商品列表

```
GET /api/seckill/products

Response:
[
    {
        "id": 1,
        "productName": "iPhone 15 Pro Max",
        "seckillPrice": 8999.00,
        "stockCount": 100,
        "startTime": "2026-03-20T10:00:00",
        "endTime": "2026-03-20T12:00:00"
    }
]
```

### 4.3 获取商品库存

```
GET /api/seckill/stock/{productId}

Response:
{
    "productId": 1,
    "stock": 85
}
```

### 4.4 手动触发缓存预热

```
POST /api/seckill/preload

Response:
{
    "message": "缓存预热完成"
}
```

---

## 五、防超卖与防重复提交机制

### 5.1 防超卖 - 三层防护

| 层级 | 机制 | 实现方式 |
|------|------|----------|
| 第一层 | Redis预扣减 | 使用DECR原子操作扣减库存 |
| 第二层 | 分布式锁 | Redisson锁保证串行化 |
| 第三层 | 数据库乐观锁 | version字段控制并发更新 |

### 5.2 防重复提交 - 三层防护

| 层级 | 机制 | 实现方式 |
|------|------|----------|
| 第一层 | Redis购买标识 | SET seckill:purchased:{productId}:{userId} |
| 第二层 | 分布式锁 | 同一用户同一商品串行化 |
| 第三层 | 数据库唯一索引 | user_purchase_record 表联合唯一索引 |

---

## 六、数据库表结构

详见 `src/main/resources/db/schema.sql`

已预置20条手机商品数据，包括：
- iPhone 15 系列 (3款)
- 华为 Mate 60 系列 (2款)
- 小米 14 系列 (3款)
- OPPO Find X7 系列 (2款)
- vivo X100 系列 (2款)
- 三星 Galaxy S24 系列 (2款)
- 一加 12 (1款)
- 荣耀 Magic6 系列 (2款)
- Redmi K70 Pro (1款)
- iQOO 12 Pro (1款)
- realme GT5 Pro (1款)

---

## 七、Redis Key 设计

| Key | 格式 | 说明 |
|-----|------|------|
| 库存 | seckill:stock:{productId} | 商品剩余库存 |
| 购买标识 | seckill:purchased:{productId}:{userId} | 用户购买标记 |
| 商品信息 | seckill:product:{productId} | 商品详情缓存 |
| 分布式锁 | seckill:lock:{productId}:{userId} | 秒杀锁 |

---

## 八、部署与运行

### 8.1 前置条件
1. MySQL 8.0.32 运行在本机:3306
2. Redis 6.2.12 运行在 192.168.124.132:6379
3. 执行 schema.sql 初始化数据库

### 8.2 启动步骤
```bash
# 1. 编译项目
mvn clean compile

# 2. 运行项目
mvn spring-boot:run

# 3. 或使用打包后的jar运行
mvn clean package
java -jar target/seckill-system-1.0.0.jar
```

### 8.3 测试接口
```bash
# 健康检查
curl http://localhost:8080/api/seckill/health

# 获取商品列表
curl http://localhost:8080/api/seckill/products

# 执行秒杀
curl -X POST http://localhost:8080/api/seckill/execute/1 \
  -H "Content-Type: application/json" \
  -d '{"userId": 10001, "productId": 1}'
```
