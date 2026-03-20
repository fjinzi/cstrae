package com.seckill.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀商品实体类
 * 对应数据库表: seckill_product
 */
@Data
@TableName("seckill_product")
public class SeckillProduct implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商品ID - 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 商品名称 - 用于展示给用户
     */
    private String productName;

    /**
     * 商品描述 - 详细介绍商品特性
     */
    private String productDescription;

    /**
     * 商品图片URL - 前端展示用
     */
    private String productImage;

    /**
     * 原价 - 商品正常售价
     */
    private BigDecimal originalPrice;

    /**
     * 秒杀价 - 活动期间的优惠价格
     */
    private BigDecimal seckillPrice;

    /**
     * 库存数量 - 当前可售库存
     */
    private Integer stockCount;

    /**
     * 总库存 - 用于记录初始库存，方便统计
     */
    private Integer totalStock;

    /**
     * 秒杀开始时间 - 活动开始时间点
     */
    private LocalDateTime startTime;

    /**
     * 秒杀结束时间 - 活动结束时间点
     */
    private LocalDateTime endTime;

    /**
     * 状态: 0-已下架 1-上架
     */
    private Integer status;

    /**
     * 乐观锁版本号 - 用于数据库层面的并发控制
     */
    @Version
    private Integer version;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 逻辑删除: 0-未删除 1-已删除
     */
    @TableLogic
    private Integer deleted;
}
