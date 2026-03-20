package com.seckill.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.seckill.constant.RedisKeyConstant;
import com.seckill.entity.SeckillProduct;
import com.seckill.mapper.SeckillProductMapper;
import com.seckill.service.SeckillProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀商品Service实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillProductServiceImpl extends ServiceImpl<SeckillProductMapper, SeckillProduct> implements SeckillProductService {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 缓存预热 - 将商品信息加载到Redis
     * 在秒杀活动开始前执行，定时任务每5分钟执行一次
     *
     * 缓存内容：
     * 1. 商品库存 - seckill:stock:{productId}
     * 2. 商品信息 - seckill:product:{productId}
     */
    @Override
    @Scheduled(fixedRate = 300000) // 每5分钟执行一次
    public void preloadCache() {
        log.info("开始执行缓存预热任务...");

        LocalDateTime now = LocalDateTime.now();

        // 查询所有上架且处于活动时间内的商品
        List<SeckillProduct> products = lambdaQuery()
                .eq(SeckillProduct::getStatus, 1)
                .le(SeckillProduct::getStartTime, now)
                .ge(SeckillProduct::getEndTime, now)
                .list();

        for (SeckillProduct product : products) {
            try {
                String stockKey = RedisKeyConstant.getStockKey(product.getId());
                String productKey = RedisKeyConstant.getProductKey(product.getId());

                // 将库存加载到Redis
                redisTemplate.opsForValue().set(stockKey, product.getStockCount(), 2, TimeUnit.HOURS);

                // 将商品信息加载到Redis
                redisTemplate.opsForValue().set(productKey, product, 2, TimeUnit.HOURS);

                log.info("商品 [{}] 缓存预热完成，库存: {}", product.getProductName(), product.getStockCount());
            } catch (Exception e) {
                log.error("商品 [{}] 缓存预热失败: {}", product.getProductName(), e.getMessage());
            }
        }

        log.info("缓存预热任务执行完成，共处理 {} 个商品", products.size());
    }

    /**
     * 获取所有可秒杀的商品列表
     *
     * @return 商品列表
     */
    @Override
    public List<SeckillProduct> listActiveProducts() {
        LocalDateTime now = LocalDateTime.now();
        return lambdaQuery()
                .eq(SeckillProduct::getStatus, 1)
                .le(SeckillProduct::getStartTime, now)
                .ge(SeckillProduct::getEndTime, now)
                .gt(SeckillProduct::getStockCount, 0)
                .list();
    }

    /**
     * 从缓存获取商品库存
     *
     * @param productId 商品ID
     * @return 库存数量
     */
    @Override
    public Long getStockFromCache(Long productId) {
        String stockKey = RedisKeyConstant.getStockKey(productId);
        Object stock = redisTemplate.opsForValue().get(stockKey);
        return stock != null ? Long.valueOf(stock.toString()) : null;
    }

    /**
     * 数据库乐观锁扣减库存
     * 作为Redis扣减失败后的兜底方案
     *
     * @param productId 商品ID
     * @return 是否扣减成功
     */
    @Override
    public boolean reduceStockInDB(Long productId) {
        // 先查询商品获取当前版本号
        SeckillProduct product = getById(productId);
        if (product == null || product.getStockCount() <= 0) {
            return false;
        }

        // 使用乐观锁扣减库存
        int affected = baseMapper.reduceStockWithVersion(productId, product.getVersion());
        return affected > 0;
    }
}
