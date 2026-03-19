package com.cstrae.seckill.controller;

import com.cstrae.seckill.dto.SeckillExecuteRequest;
import com.cstrae.seckill.dto.SeckillResult;
import com.cstrae.seckill.service.SeckillService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;

@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    private static final Logger log = LoggerFactory.getLogger(SeckillController.class);

    @Resource
    private SeckillService seckillService;

    @PostMapping("/execute/{productId}")
    public SeckillResult executeSeckill(
            @PathVariable Long productId,
            @RequestParam Long userId) {
        
        log.info("收到秒杀请求：用户 ID={}, 商品 ID={}", userId, productId);
        
        SeckillExecuteRequest request = new SeckillExecuteRequest();
        request.setUserId(userId);
        request.setProductId(productId);
        
        return seckillService.executeSeckill(request);
    }

    @PostMapping("/warmup")
    public SeckillResult warmUpCache() {
        log.info("收到缓存预热请求");
        seckillService.warmUpCache();
        return SeckillResult.success("缓存预热完成");
    }
}
