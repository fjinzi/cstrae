package com.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seckill.entity.SeckillOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 秒杀订单Mapper
 */
@Mapper
public interface SeckillOrderMapper extends BaseMapper<SeckillOrder> {

    /**
     * 根据用户ID和商品ID查询订单数量
     * 用于校验用户是否已购买
     *
     * @param userId    用户ID
     * @param productId 商品ID
     * @return 订单数量
     */
    @Select("SELECT COUNT(*) FROM seckill_order WHERE user_id = #{userId} AND product_id = #{productId} AND deleted = 0")
    int countByUserIdAndProductId(@Param("userId") Long userId, @Param("productId") Long productId);
}
