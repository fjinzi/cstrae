package com.seckill.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀订单实体类
 * 对应数据库表: seckill_order
 */
@Data
@TableName("seckill_order")
public class SeckillOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单ID - 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 订单编号 - 唯一标识，用于查询和支付
     */
    private String orderNo;

    /**
     * 用户ID - 下单用户标识
     */
    private Long userId;

    /**
     * 商品ID - 购买的商品
     */
    private Long productId;

    /**
     * 商品名称 - 冗余存储，方便查询展示
     */
    private String productName;

    /**
     * 秒杀价格 - 下单时的秒杀价
     */
    private BigDecimal seckillPrice;

    /**
     * 购买数量 - 默认1件（秒杀通常限购）
     */
    private Integer quantity;

    /**
     * 订单总金额 - seckill_price * quantity
     */
    private BigDecimal totalAmount;

    /**
     * 订单状态: 0-未支付 1-已支付 2-已取消 3-已退款
     */
    private Integer status;

    /**
     * 创建时间 - 订单生成时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 支付时间 - 用户支付时间
     */
    private LocalDateTime payTime;

    /**
     * 逻辑删除
     */
    @TableLogic
    private Integer deleted;
}
