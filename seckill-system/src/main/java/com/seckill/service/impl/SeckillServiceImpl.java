package com.seckill.service.impl;

import com.seckill.constant.RedisKeyConstant;
import com.seckill.dto.SeckillRequest;
import com.seckill.dto.SeckillResult;
import com.seckill.entity.SeckillOrder;
import com.seckill.entity.SeckillProduct;
import com.seckill.entity.UserPurchaseRecord;
import com.seckill.mapper.SeckillOrderMapper;
import com.seckill.mapper.UserPurchaseRecordMapper;
import com.seckill.service.SeckillProductService;
import com.seckill.service.SeckillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀Service实现类
 *
 * 核心设计原则：
 * 1. 分布式锁粒度：基于 UserID + ProductID，确保同一用户对同一商品的请求串行化
 * 2. 锁超时：使用Redisson看门狗机制，自动续期，避免业务未完成锁被释放
 * 3. 防超卖：Redis预扣减 + 数据库乐观锁兜底
 * 4. 防重复提交：Redis原子操作检查用户购买标识 + 数据库唯一索引兜底
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillServiceImpl implements SeckillService {

    private final RedissonClient redissonClient;
    private final RedisTemplate<String, Object> redisTemplate;
    private final SeckillProductService seckillProductService;
    private final SeckillOrderMapper seckillOrderMapper;
    private final UserPurchaseRecordMapper userPurchaseRecordMapper;

    // 锁等待时间（秒）
    private static final long LOCK_WAIT_TIME = 3;
    // 锁自动释放时间（秒）- 不设置则启用看门狗自动续期
    private static final long LOCK_LEASE_TIME = -1;

    /**
     * 执行秒杀
     *
     * 完整流程：
     * 1. 【参数校验】校验用户ID和商品ID
     * 2. 【获取锁】使用Redisson获取分布式锁，锁粒度：productId:userId
     * 3. 【双重检查】获取锁后再次检查库存和用户购买状态（防止等待锁期间状态变化）
     * 4. 【扣减库存】Redis原子扣减库存（DECR）
     * 5. 【创建订单】生成订单记录
     * 6. 【记录购买】Redis设置用户购买标识，数据库记录购买记录
     * 7. 【释放锁】finally块确保锁释放
     *
     * @param request 秒杀请求
     * @return 秒杀结果
     */
    @Override
    public SeckillResult executeSeckill(SeckillRequest request) {
        Long userId = request.getUserId();
        Long productId = request.getProductId();

        // 1. 参数校验
        if (userId == null || productId == null) {
            return SeckillResult.fail("参数错误");
        }

        // 构建锁Key - 粒度：用户+商品，确保同一用户对同一商品串行化
        String lockKey = RedisKeyConstant.getLockKey(productId, userId);
        RLock lock = redissonClient.getLock(lockKey);

        boolean isLocked = false;
        try {
            // 2. 尝试获取分布式锁
            // waitTime: 等待锁的最大时间，超过则放弃
            // leaseTime: 锁自动释放时间，-1表示启用看门狗自动续期
            isLocked = lock.tryLock(LOCK_WAIT_TIME, LOCK_LEASE_TIME, TimeUnit.SECONDS);

            if (!isLocked) {
                log.warn("用户 [{}] 获取锁失败，可能正在处理中", userId);
                return SeckillResult.fail("操作过于频繁，请稍后再试");
            }

            log.info("用户 [{}] 成功获取锁 [{}]", userId, lockKey);

            // 3. 执行秒杀核心逻辑
            return doSeckill(userId, productId);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("用户 [{}] 秒杀被中断", userId, e);
            return SeckillResult.fail("系统繁忙，请稍后再试");
        } finally {
            // 7. 释放锁 - 确保在finally中释放，避免死锁
            if (isLocked && lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.info("用户 [{}] 释放锁 [{}]", userId, lockKey);
            }
        }
    }

    /**
     * 秒杀核心逻辑
     * 在锁保护下执行的原子操作
     */
    @Transactional(rollbackFor = Exception.class)
    public SeckillResult doSeckill(Long userId, Long productId) {
        // 3.1 检查用户是否已购买（Redis快速检查）
        String userPurchasedKey = RedisKeyConstant.getUserPurchasedKey(productId, userId);
        Boolean hasPurchased = redisTemplate.hasKey(userPurchasedKey);
        if (Boolean.TRUE.equals(hasPurchased)) {
            log.warn("用户 [{}] 重复购买商品 [{}]", userId, productId);
            return SeckillResult.fail("您已购买过该商品，每人限购一件");
        }

        // 3.2 数据库兜底检查（防止Redis数据丢失）
        int purchaseCount = userPurchaseRecordMapper.existsByUserIdAndProductId(userId, productId);
        if (purchaseCount > 0) {
            // 补偿Redis缓存
            redisTemplate.opsForValue().set(userPurchasedKey, "1", 1, TimeUnit.DAYS);
            return SeckillResult.fail("您已购买过该商品，每人限购一件");
        }

        // 4. 检查并扣减库存（Redis原子操作）
        String stockKey = RedisKeyConstant.getStockKey(productId);
        Long stock = redisTemplate.opsForValue().decrement(stockKey);

        if (stock == null) {
            // Redis中没有库存数据，从数据库加载
            SeckillProduct product = seckillProductService.getById(productId);
            if (product == null || product.getStockCount() <= 0) {
                return SeckillResult.fail("商品不存在或已售罄");
            }
            // 加载到Redis并重试
            redisTemplate.opsForValue().set(stockKey, product.getStockCount() - 1);
            stock = (long) product.getStockCount() - 1;
        }

        if (stock < 0) {
            // 库存不足，回滚Redis库存
            redisTemplate.opsForValue().increment(stockKey);
            log.warn("商品 [{}] 库存不足", productId);
            return SeckillResult.fail("商品已售罄");
        }

        // 5. 获取商品信息
        String productKey = RedisKeyConstant.getProductKey(productId);
        SeckillProduct product = (SeckillProduct) redisTemplate.opsForValue().get(productKey);
        if (product == null) {
            product = seckillProductService.getById(productId);
        }

        // 6. 创建订单
        String orderNo = generateOrderNo(userId, productId);
        SeckillOrder order = new SeckillOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setProductId(productId);
        order.setProductName(product != null ? product.getProductName() : "");
        order.setSeckillPrice(product != null ? product.getSeckillPrice() : BigDecimal.ZERO);
        order.setQuantity(1);
        order.setTotalAmount(product != null ? product.getSeckillPrice() : BigDecimal.ZERO);
        order.setStatus(0);
        order.setCreateTime(LocalDateTime.now());

        seckillOrderMapper.insert(order);

        // 7. 记录用户购买标识（Redis）
        redisTemplate.opsForValue().set(userPurchasedKey, "1", 1, TimeUnit.DAYS);

        // 8. 记录用户购买记录（数据库兜底）
        UserPurchaseRecord record = new UserPurchaseRecord();
        record.setUserId(userId);
        record.setProductId(productId);
        record.setOrderId(order.getId());
        record.setCreateTime(LocalDateTime.now());
        userPurchaseRecordMapper.insert(record);

        // 9. 异步更新数据库库存（实际项目中可使用MQ）
        // 这里简化处理，直接更新
        updateDatabaseStock(productId);

        log.info("用户 [{}] 秒杀商品 [{}] 成功，订单号: {}", userId, productId, orderNo);
        return SeckillResult.success(orderNo);
    }

    /**
     * 更新数据库库存
     * 使用乐观锁确保不超卖
     */
    private void updateDatabaseStock(Long productId) {
        boolean success = seckillProductService.reduceStockInDB(productId);
        if (!success) {
            log.warn("商品 [{}] 数据库库存扣减失败，可能库存不足", productId);
        }
    }

    /**
     * 生成订单号
     * 格式：SK + 时间戳(14位) + 用户ID后4位 + 随机数(4位)
     */
    private String generateOrderNo(Long userId, Long productId) {
        String timestamp = LocalDateTime.now().toString()
                .replace("-", "")
                .replace(":", "")
                .replace("T", "")
                .replace(".", "");
        String userPart = String.format("%04d", userId % 10000);
        String randomPart = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "SK" + timestamp.substring(0, 14) + userPart + randomPart;
    }

    /**
     * 获取商品剩余库存
     *
     * @param productId 商品ID
     * @return 库存数量
     */
    @Override
    public Long getRemainingStock(Long productId) {
        // 优先从Redis获取
        Long stock = seckillProductService.getStockFromCache(productId);
        if (stock != null) {
            return stock;
        }
        // Redis中没有，从数据库获取
        SeckillProduct product = seckillProductService.getById(productId);
        return product != null ? (long) product.getStockCount() : 0L;
    }
}
