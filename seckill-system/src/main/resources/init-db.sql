-- Create database
CREATE DATABASE IF NOT EXISTS `seckill_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE `seckill_db`;

-- Drop tables if exist
DROP TABLE IF EXISTS `seckill_order`;
DROP TABLE IF EXISTS `seckill_product`;

-- Create seckill_product table
CREATE TABLE `seckill_product` (
  `id` bigint(20) NOT NULL COMMENT 'Product ID',
  `product_name` varchar(200) NOT NULL COMMENT 'Product Name',
  `product_desc` varchar(500) DEFAULT NULL COMMENT 'Product Description',
  `original_price` decimal(10,2) NOT NULL COMMENT 'Original Price',
  `seckill_price` decimal(10,2) NOT NULL COMMENT 'Seckill Price',
  `stock_count` int(11) NOT NULL DEFAULT '0' COMMENT 'Total Stock',
  `available_stock` int(11) NOT NULL DEFAULT '0' COMMENT 'Available Stock',
  `start_time` datetime DEFAULT NULL COMMENT 'Start Time',
  `end_time` datetime DEFAULT NULL COMMENT 'End Time',
  `version` int(11) NOT NULL DEFAULT '0' COMMENT 'Optimistic Lock Version',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT 'Logical Delete 0-No 1-Yes',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create Time',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update Time',
  PRIMARY KEY (`id`),
  KEY `idx_start_time` (`start_time`),
  KEY `idx_end_time` (`end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Seckill Product Table';

-- Create seckill_order table
CREATE TABLE `seckill_order` (
  `id` bigint(20) NOT NULL COMMENT 'Order ID',
  `user_id` bigint(20) NOT NULL COMMENT 'User ID',
  `product_id` bigint(20) NOT NULL COMMENT 'Product ID',
  `product_name` varchar(200) NOT NULL COMMENT 'Product Name',
  `seckill_price` decimal(10,2) NOT NULL COMMENT 'Seckill Price',
  `order_no` varchar(64) NOT NULL COMMENT 'Order Number',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT 'Order Status 1-Pending 2-Paid 3-Cancelled',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create Time',
  `pay_time` datetime DEFAULT NULL COMMENT 'Pay Time',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_product_id` (`product_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Seckill Order Table';

-- Insert 20 mobile phone products
INSERT INTO `seckill_product` (`id`, `product_name`, `product_desc`, `original_price`, `seckill_price`, `stock_count`, `available_stock`, `start_time`, `end_time`, `version`, `deleted`) VALUES
(1700000000000000001, 'iPhone 15 Pro Max', 'Apple 15 Pro Max 256GB Titanium', 9999.00, 7999.00, 100, 100, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000002, 'iPhone 15 Pro', 'Apple 15 Pro 128GB Space Black', 7999.00, 6499.00, 150, 150, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000003, 'iPhone 15 Plus', 'Apple 15 Plus 128GB Pink', 6999.00, 5499.00, 200, 200, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000004, 'iPhone 15', 'Apple 15 128GB Green', 5999.00, 4799.00, 300, 300, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000005, 'Huawei Mate 60 Pro', 'Huawei Mate60 Pro 12GB+512GB Green', 6999.00, 5999.00, 200, 200, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000006, 'Huawei Mate 60', 'Huawei Mate60 12GB+256GB Silver', 5499.00, 4699.00, 250, 250, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000007, 'Xiaomi 14 Pro', 'Xiaomi 14 Pro 16GB+512GB Titanium', 4999.00, 3999.00, 300, 300, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000008, 'Xiaomi 14', 'Xiaomi 14 12GB+256GB Green', 3999.00, 3299.00, 400, 400, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000009, 'OPPO Find X7 Ultra', 'OPPO Find X7 Ultra 16GB+512GB Blue', 5999.00, 4999.00, 150, 150, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000010, 'OPPO Find X7', 'OPPO Find X7 12GB+256GB Silver', 3999.00, 3299.00, 200, 200, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000011, 'vivo X100 Pro', 'vivo X100 Pro 16GB+512GB Orange', 4999.00, 4299.00, 180, 180, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000012, 'vivo X100', 'vivo X100 12GB+256GB White', 3999.00, 3399.00, 250, 250, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000013, 'Honor Magic6 Pro', 'Honor Magic6 Pro 16GB+512GB Gold', 5699.00, 4799.00, 200, 200, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000014, 'Honor Magic6', 'Honor Magic6 12GB+256GB Green', 4399.00, 3699.00, 300, 300, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000015, 'Samsung Galaxy S24 Ultra', 'Samsung S24 Ultra 12GB+512GB Gray', 9699.00, 7999.00, 100, 100, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000016, 'Samsung Galaxy S24+', 'Samsung S24+ 12GB+256GB Purple', 6999.00, 5799.00, 150, 150, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000017, 'OnePlus 12', 'OnePlus 12 16GB+512GB Green', 4299.00, 3599.00, 250, 250, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000018, 'realme GT5 Pro', 'realme GT5 Pro 16GB+512GB White', 3299.00, 2799.00, 300, 300, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000019, 'iQOO 12 Pro', 'iQOO 12 Pro 16GB+512GB Legend', 4999.00, 4299.00, 200, 200, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0),
(1700000000000000020, 'Redmi K70 Pro', 'Redmi K70 Pro 16GB+512GB Black', 3299.00, 2699.00, 400, 400, '2026-03-19 00:00:00', '2026-12-31 23:59:59', 0, 0);

COMMIT;
