package com.seckill.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.seckill.entity.SeckillProduct;

import java.util.List;

/**
 * 秒杀商品Service接口
 */
public interface SeckillProductService extends IService<SeckillProduct> {

    /**
     * 缓存预热 - 将商品信息加载到Redis
     * 在秒杀活动开始前执行
     */
    void preloadCache();

    /**
     * 获取所有可秒杀的商品列表
     *
     * @return 商品列表
     */
    List<SeckillProduct> listActiveProducts();

    /**
     * 从缓存获取商品库存
     *
     * @param productId 商品ID
     * @return 库存数量
     */
    Long getStockFromCache(Long productId);

    /**
     * 数据库乐观锁扣减库存
     * 作为Redis扣减失败后的兜底方案
     *
     * @param productId 商品ID
     * @return 是否扣减成功
     */
    boolean reduceStockInDB(Long productId);
}
