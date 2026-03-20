package com.seckill.controller;

import com.seckill.dto.SeckillRequest;
import com.seckill.dto.SeckillResult;
import com.seckill.entity.SeckillProduct;
import com.seckill.service.SeckillProductService;
import com.seckill.service.SeckillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 秒杀Controller
 * 提供秒杀相关的RESTful API接口
 */
@Slf4j
@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;
    private final SeckillProductService seckillProductService;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 执行秒杀
     * POST /api/seckill/execute/{productId}
     *
     * 请求体：
     * {
     *   "userId": 10001,
     *   "productId": 1
     * }
     *
     * @param productId 商品ID（路径参数）
     * @param request   秒杀请求（包含userId）
     * @return 秒杀结果
     */
    @PostMapping("/execute/{productId}")
    public ResponseEntity<SeckillResult> executeSeckill(
            @PathVariable Long productId,
            @Valid @RequestBody SeckillRequest request) {

        log.info("收到秒杀请求 - 用户: {}, 商品: {}", request.getUserId(), productId);

        // 校验路径参数和请求体中的商品ID是否一致
        if (!productId.equals(request.getProductId())) {
            return ResponseEntity.badRequest().body(SeckillResult.fail("商品ID不匹配"));
        }

        // 执行秒杀
        SeckillResult result = seckillService.executeSeckill(request);

        if (result.getSuccess()) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.ok(result); // 业务失败也返回200，通过success字段标识
        }
    }

    /**
     * 获取商品列表
     * GET /api/seckill/products
     *
     * @return 可秒杀商品列表
     */
    @GetMapping("/products")
    public ResponseEntity<List<SeckillProduct>> listProducts() {
        List<SeckillProduct> products = seckillProductService.listActiveProducts();
        return ResponseEntity.ok(products);
    }

    /**
     * 获取商品库存
     * GET /api/seckill/stock/{productId}
     *
     * @param productId 商品ID
     * @return 库存信息
     */
    @GetMapping("/stock/{productId}")
    public ResponseEntity<Map<String, Object>> getStock(@PathVariable Long productId) {
        Long stock = seckillService.getRemainingStock(productId);

        Map<String, Object> result = new HashMap<>();
        result.put("productId", productId);
        result.put("stock", stock);

        return ResponseEntity.ok(result);
    }

    /**
     * 手动触发缓存预热
     * POST /api/seckill/preload
     * 仅用于测试或管理员手动触发
     */
    @PostMapping("/preload")
    public ResponseEntity<Map<String, String>> preloadCache() {
        seckillProductService.preloadCache();

        Map<String, String> result = new HashMap<>();
        result.put("message", "缓存预热完成");
        return ResponseEntity.ok(result);
    }

    /**
     * 健康检查接口
     * GET /api/seckill/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> result = new HashMap<>();
        result.put("status", "UP");
        result.put("service", "seckill-system");
        return ResponseEntity.ok(result);
    }

    /**
     * 重置测试数据（仅用于测试）
     * POST /api/seckill/reset/{productId}
     * 清空指定商品的购买记录和Redis缓存
     */
    @PostMapping("/reset/{productId}")
    public ResponseEntity<Map<String, String>> resetTestData(@PathVariable Long productId) {
        // 删除Redis中的库存缓存
        String stockKey = "seckill:stock:" + productId;
        redisTemplate.delete(stockKey);

        // 删除Redis中的商品信息缓存
        String productKey = "seckill:product:" + productId;
        redisTemplate.delete(productKey);

        // 删除所有与该商品相关的购买记录缓存
        String purchasedPattern = "seckill:purchased:" + productId + ":*";
        var keys = redisTemplate.keys(purchasedPattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }

        // 重新加载缓存
        seckillProductService.preloadCache();

        Map<String, String> result = new HashMap<>();
        result.put("message", "商品 " + productId + " 测试数据已重置");
        return ResponseEntity.ok(result);
    }
}
