package com.seckill.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 秒杀结果DTO
 */
@Data
public class SeckillResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 响应码
     */
    private Integer code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 订单号（成功时返回）
     */
    private String orderNo;

    public static SeckillResult success(String orderNo) {
        SeckillResult result = new SeckillResult();
        result.setSuccess(true);
        result.setCode(200);
        result.setMessage("秒杀成功");
        result.setOrderNo(orderNo);
        return result;
    }

    public static SeckillResult fail(String message) {
        SeckillResult result = new SeckillResult();
        result.setSuccess(false);
        result.setCode(500);
        result.setMessage(message);
        return result;
    }

    public static SeckillResult fail(Integer code, String message) {
        SeckillResult result = new SeckillResult();
        result.setSuccess(false);
        result.setCode(code);
        result.setMessage(message);
        return result;
    }
}
