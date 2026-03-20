package com.seckill.constant;

/**
 * Redis Key常量定义
 */
public class RedisKeyConstant {

    /**
     * 秒杀商品库存Key前缀
     * 格式: seckill:stock:{productId}
     */
    public static final String SECKILL_STOCK_KEY_PREFIX = "seckill:stock:";

    /**
     * 用户购买标识Key前缀
     * 格式: seckill:purchased:{productId}:{userId}
     */
    public static final String USER_PURCHASED_KEY_PREFIX = "seckill:purchased:";

    /**
     * 秒杀商品信息Key前缀
     * 格式: seckill:product:{productId}
     */
    public static final String SECKILL_PRODUCT_KEY_PREFIX = "seckill:product:";

    /**
     * 分布式锁Key前缀
     * 格式: seckill:lock:{productId}:{userId}
     */
    public static final String SECKILL_LOCK_KEY_PREFIX = "seckill:lock:";

    /**
     * 获取库存Key
     */
    public static String getStockKey(Long productId) {
        return SECKILL_STOCK_KEY_PREFIX + productId;
    }

    /**
     * 获取用户购买标识Key
     */
    public static String getUserPurchasedKey(Long productId, Long userId) {
        return USER_PURCHASED_KEY_PREFIX + productId + ":" + userId;
    }

    /**
     * 获取商品信息Key
     */
    public static String getProductKey(Long productId) {
        return SECKILL_PRODUCT_KEY_PREFIX + productId;
    }

    /**
     * 获取分布式锁Key
     */
    public static String getLockKey(Long productId, Long userId) {
        return SECKILL_LOCK_KEY_PREFIX + productId + ":" + userId;
    }
}
