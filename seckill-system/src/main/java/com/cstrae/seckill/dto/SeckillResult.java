package com.cstrae.seckill.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class SeckillResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer code;

    private String message;

    private Object data;

    public static SeckillResult success(String message, Object data) {
        SeckillResult result = new SeckillResult();
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        return result;
    }

    public static SeckillResult success(String message) {
        return success(message, null);
    }

    public static SeckillResult error(String message) {
        SeckillResult result = new SeckillResult();
        result.setCode(500);
        result.setMessage(message);
        return result;
    }

    public static SeckillResult error(Integer code, String message) {
        SeckillResult result = new SeckillResult();
        result.setCode(code);
        result.setMessage(message);
        return result;
    }
}
