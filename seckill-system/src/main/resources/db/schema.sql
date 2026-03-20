-- 秒杀系统数据库初始化脚本
-- H2 Database Compatible

-- 秒杀商品表
CREATE TABLE IF NOT EXISTS seckill_product (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_name VARCHAR(200) NOT NULL,
    product_description VARCHAR(500),
    product_image VARCHAR(500),
    original_price DECIMAL(10, 2) NOT NULL,
    seckill_price DECIMAL(10, 2) NOT NULL,
    stock_count INT NOT NULL DEFAULT 0,
    total_stock INT NOT NULL DEFAULT 0,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    status TINYINT DEFAULT 1,
    version INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_start_time ON seckill_product(start_time);
CREATE INDEX IF NOT EXISTS idx_end_time ON seckill_product(end_time);
CREATE INDEX IF NOT EXISTS idx_status ON seckill_product(status);

-- 秒杀订单表
CREATE TABLE IF NOT EXISTS seckill_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(200),
    seckill_price DECIMAL(10, 2) NOT NULL,
    quantity INT DEFAULT 1,
    total_amount DECIMAL(10, 2),
    status TINYINT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    pay_time TIMESTAMP,
    deleted TINYINT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_user_id ON seckill_order(user_id);
CREATE INDEX IF NOT EXISTS idx_product_id ON seckill_order(product_id);
CREATE INDEX IF NOT EXISTS idx_order_no ON seckill_order(order_no);
CREATE INDEX IF NOT EXISTS idx_user_product ON seckill_order(user_id, product_id);
CREATE INDEX IF NOT EXISTS idx_create_time ON seckill_order(create_time);

-- 用户购买记录表
CREATE TABLE IF NOT EXISTS user_purchase_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    order_id BIGINT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_user_product ON user_purchase_record(user_id, product_id);
CREATE INDEX IF NOT EXISTS idx_purchase_product_id ON user_purchase_record(product_id);

-- 插入20条手机商品数据
INSERT INTO seckill_product (product_name, product_description, product_image, original_price, seckill_price, stock_count, total_stock, start_time, end_time, status) VALUES
('iPhone 15 Pro Max', '苹果最新旗舰手机，钛金属边框，A17 Pro芯片', 'https://example.com/iphone15pm.jpg', 9999.00, 8999.00, 100, 100, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('iPhone 15 Pro', '苹果专业版手机，A17 Pro芯片，4800万像素', 'https://example.com/iphone15p.jpg', 7999.00, 7199.00, 150, 150, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('iPhone 15', '苹果标准版，A16芯片，灵动岛设计', 'https://example.com/iphone15.jpg', 5999.00, 5399.00, 200, 200, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('华为 Mate 60 Pro', '华为旗舰，麒麟9000S芯片，卫星通话', 'https://example.com/mate60pro.jpg', 6999.00, 6499.00, 80, 80, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('华为 Mate 60', '华为标准版，超可靠玄武架构', 'https://example.com/mate60.jpg', 5499.00, 4999.00, 120, 120, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('小米 14 Ultra', '徕卡影像旗舰，骁龙8 Gen3', 'https://example.com/mi14ultra.jpg', 6499.00, 5999.00, 100, 100, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('小米 14 Pro', '小米专业版，2K屏幕，120W快充', 'https://example.com/mi14pro.jpg', 4999.00, 4599.00, 150, 150, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('小米 14', '小米标准版，骁龙8 Gen3', 'https://example.com/mi14.jpg', 3999.00, 3699.00, 200, 200, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('OPPO Find X7 Ultra', '双潜望长焦，哈苏影像', 'https://example.com/findx7u.jpg', 5999.00, 5499.00, 80, 80, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('OPPO Find X7', '天玑9300，超光影三主摄', 'https://example.com/findx7.jpg', 3999.00, 3699.00, 120, 120, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('vivo X100 Pro', '蔡司APO超级长焦，天玑9300', 'https://example.com/x100pro.jpg', 4999.00, 4599.00, 100, 100, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('vivo X100', '蔡司超级长焦，蓝晶芯片技术', 'https://example.com/x100.jpg', 3999.00, 3699.00, 150, 150, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('三星 Galaxy S24 Ultra', 'AI手机，骁龙8 Gen3，S Pen', 'https://example.com/s24ultra.jpg', 9699.00, 8699.00, 60, 60, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('三星 Galaxy S24+', 'AI手机，2K屏幕，45W快充', 'https://example.com/s24plus.jpg', 6999.00, 6399.00, 80, 80, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('一加 12', '骁龙8 Gen3，2K东方屏', 'https://example.com/oneplus12.jpg', 4299.00, 3999.00, 120, 120, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('荣耀 Magic6 Pro', '荣耀旗舰，鹰眼相机，青海湖电池', 'https://example.com/magic6pro.jpg', 5699.00, 5299.00, 100, 100, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('荣耀 Magic6', '荣耀标准版，巨犀玻璃', 'https://example.com/magic6.jpg', 4399.00, 4099.00, 150, 150, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('Redmi K70 Pro', '骁龙8 Gen3，2K中国屏', 'https://example.com/k70pro.jpg', 3299.00, 2999.00, 200, 200, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('iQOO 12 Pro', '电竞旗舰，骁龙8 Gen3，120W快充', 'https://example.com/iqoo12pro.jpg', 4999.00, 4599.00, 80, 80, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1),
('realme GT5 Pro', '骁龙8 Gen3，IMX890潜望长焦', 'https://example.com/gt5pro.jpg', 3298.00, 2998.00, 150, 150, '2026-03-01 00:00:00', '2026-12-31 23:59:59', 1);
