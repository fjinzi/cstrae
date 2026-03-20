package com.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seckill.entity.UserPurchaseRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户购买记录Mapper
 */
@Mapper
public interface UserPurchaseRecordMapper extends BaseMapper<UserPurchaseRecord> {

    /**
     * 查询用户是否已购买该商品
     *
     * @param userId    用户ID
     * @param productId 商品ID
     * @return 购买记录数量
     */
    @Select("SELECT COUNT(*) FROM user_purchase_record WHERE user_id = #{userId} AND product_id = #{productId}")
    int existsByUserIdAndProductId(@Param("userId") Long userId, @Param("productId") Long productId);
}
