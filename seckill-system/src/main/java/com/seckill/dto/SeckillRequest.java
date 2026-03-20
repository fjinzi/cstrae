package com.seckill.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 秒杀请求DTO
 */
@Data
public class SeckillRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID - 实际项目中从登录会话获取
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 商品ID
     */
    @NotNull(message = "商品ID不能为空")
    private Long productId;
}
