package com.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seckill.entity.SeckillProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 秒杀商品Mapper
 */
@Mapper
public interface SeckillProductMapper extends BaseMapper<SeckillProduct> {

    /**
     * 乐观锁扣减库存
     * 通过version字段实现乐观锁，防止超卖
     *
     * @param productId 商品ID
     * @param version   当前版本号
     * @return 影响行数，大于0表示扣减成功
     */
    @Update("UPDATE seckill_product SET stock_count = stock_count - 1, version = version + 1 " +
            "WHERE id = #{productId} AND stock_count > 0 AND version = #{version}")
    int reduceStockWithVersion(@Param("productId") Long productId, @Param("version") Integer version);
}
