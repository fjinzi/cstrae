package com.seckill.service;

import com.seckill.dto.SeckillRequest;
import com.seckill.dto.SeckillResult;

/**
 * 秒杀Service接口
 */
public interface SeckillService {

    /**
     * 执行秒杀
     * 核心流程：
     * 1. 参数校验
     * 2. 获取分布式锁
     * 3. 检查库存
     * 4. 检查用户是否已购买（一人一单）
     * 5. 扣减库存
     * 6. 创建订单
     * 7. 记录用户购买标识
     * 8. 释放锁
     *
     * @param request 秒杀请求
     * @return 秒杀结果
     */
    SeckillResult executeSeckill(SeckillRequest request);

    /**
     * 获取商品剩余库存
     *
     * @param productId 商品ID
     * @return 库存数量
     */
    Long getRemainingStock(Long productId);
}
