package com.cstrae.seckill.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cstrae.seckill.dto.SeckillExecuteRequest;
import com.cstrae.seckill.dto.SeckillResult;
import com.cstrae.seckill.entity.SeckillOrder;
import com.cstrae.seckill.entity.SeckillProduct;
import com.cstrae.seckill.mapper.SeckillOrderMapper;
import com.cstrae.seckill.mapper.SeckillProductMapper;
import com.cstrae.seckill.service.SeckillService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class SeckillServiceImpl implements SeckillService {

    private static final Logger log = LoggerFactory.getLogger(SeckillServiceImpl.class);

    private static final String SECKILL_STOCK_KEY_PREFIX = "seckill:stock:";
    private static final String SECKILL_USER_ORDER_KEY_PREFIX = "seckill:user:order:";
    private static final String SECKILL_LOCK_KEY_PREFIX = "seckill:lock:";

    private final RedissonClient redissonClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final SeckillProductMapper seckillProductMapper;
    private final SeckillOrderMapper seckillOrderMapper;

    public SeckillServiceImpl(RedissonClient redissonClient,
                              StringRedisTemplate stringRedisTemplate,
                              SeckillProductMapper seckillProductMapper,
                              SeckillOrderMapper seckillOrderMapper) {
        this.redissonClient = redissonClient;
        this.stringRedisTemplate = stringRedisTemplate;
        this.seckillProductMapper = seckillProductMapper;
        this.seckillOrderMapper = seckillOrderMapper;
    }

    @Override
    public void warmUpCache() {
        log.info("开始缓存预热：加载秒杀商品库存到 Redis");
        
        LambdaQueryWrapper<SeckillProduct> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SeckillProduct::getDeleted, 0);
        List<SeckillProduct> products = seckillProductMapper.selectList(queryWrapper);
        
        for (SeckillProduct product : products) {
            String stockKey = SECKILL_STOCK_KEY_PREFIX + product.getId();
            stringRedisTemplate.opsForValue().set(stockKey, String.valueOf(product.getAvailableStock()));
            log.info("商品 {} 库存已加载到 Redis，库存数量：{}", product.getProductName(), product.getAvailableStock());
        }
        
        log.info("缓存预热完成，共加载 {} 个商品", products.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SeckillResult executeSeckill(SeckillExecuteRequest request) {
        Long userId = request.getUserId();
        Long productId = request.getProductId();

        String lockKey = SECKILL_LOCK_KEY_PREFIX + productId + ":" + userId;
        RLock lock = redissonClient.getLock(lockKey);

        boolean isLocked = false;
        try {
            isLocked = lock.tryLock(0, 30, TimeUnit.SECONDS);
            
            if (!isLocked) {
                log.warn("用户 {} 获取锁失败，商品 {}", userId, productId);
                return SeckillResult.error(429, "系统繁忙，请稍后再试");
            }

            return executeSeckillLogic(userId, productId);

        } catch (InterruptedException e) {
            log.error("获取锁被中断，用户 {}，商品 {}", userId, productId, e);
            Thread.currentThread().interrupt();
            return SeckillResult.error("系统异常");
        } finally {
            if (isLocked && lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.debug("用户 {} 释放锁，商品 {}", userId, productId);
            }
        }
    }

    private SeckillResult executeSeckillLogic(Long userId, Long productId) {
        String stockKey = SECKILL_STOCK_KEY_PREFIX + productId;
        String userOrderKey = SECKILL_USER_ORDER_KEY_PREFIX + productId + ":" + userId;

        Boolean hasOrdered = stringRedisTemplate.hasKey(userOrderKey);
        if (Boolean.TRUE.equals(hasOrdered)) {
            log.info("用户 {} 已购买过商品 {}，拒绝重复下单", userId, productId);
            return SeckillResult.error(400, "您已购买过该商品，不能重复购买");
        }

        String stockValue = stringRedisTemplate.opsForValue().get(stockKey);
        if (stockValue == null || Integer.parseInt(stockValue) <= 0) {
            log.info("商品 {} 库存不足或已售罄", productId);
            return SeckillResult.error(400, "商品库存不足");
        }

        long decrementedStock = stringRedisTemplate.opsForValue().decrement(stockKey);
        if (decrementedStock < 0) {
            stringRedisTemplate.opsForValue().increment(stockKey);
            log.info("商品 {} 库存扣减失败，已回滚", productId);
            return SeckillResult.error(400, "商品库存不足");
        }

        log.info("用户 {} 预扣减商品 {} 库存成功，剩余库存：{}", userId, productId, decrementedStock);

        try {
            SeckillProduct product = seckillProductMapper.selectById(productId);
            
            if (product == null) {
                log.error("商品 {} 不存在", productId);
                throw new RuntimeException("商品不存在");
            }

            if (product.getStartTime() != null && LocalDateTime.now().isBefore(product.getStartTime())) {
                log.info("商品 {} 秒杀活动尚未开始", productId);
                throw new RuntimeException("秒杀活动尚未开始");
            }

            if (product.getEndTime() != null && LocalDateTime.now().isAfter(product.getEndTime())) {
                log.info("商品 {} 秒杀活动已结束", productId);
                throw new RuntimeException("秒杀活动已结束");
            }

            if (product.getAvailableStock() <= 0) {
                log.info("数据库查询商品 {} 库存不足", productId);
                throw new RuntimeException("商品库存不足");
            }

            int updated = seckillProductMapper.decreaseStock(productId, product.getVersion());
            
            if (updated == 0) {
                log.info("商品 {} 数据库更新失败（乐观锁保护）", productId);
                throw new RuntimeException("秒杀失败，系统繁忙");
            }

            SeckillOrder order = new SeckillOrder();
            order.setId(IdUtil.getSnowflakeNextId());
            order.setUserId(userId);
            order.setProductId(productId);
            order.setProductName(product.getProductName());
            order.setSeckillPrice(product.getSeckillPrice());
            order.setOrderNo(IdUtil.fastSimpleUUID());
            order.setStatus(1);
            order.setCreateTime(LocalDateTime.now());

            seckillOrderMapper.insert(order);

            stringRedisTemplate.opsForValue().set(userOrderKey, order.getOrderNo(), 24, TimeUnit.HOURS);

            log.info("用户 {} 秒杀商品 {} 成功，订单号：{}", userId, productId, order.getOrderNo());
            
            return SeckillResult.success("秒杀成功", order.getOrderNo());

        } catch (Exception e) {
            stringRedisTemplate.opsForValue().increment(stockKey);
            log.error("用户 {} 秒杀商品 {} 失败，已回滚库存：{}", userId, productId, e.getMessage(), e);
            return SeckillResult.error(500, "秒杀失败：" + e.getMessage());
        }
    }
}
