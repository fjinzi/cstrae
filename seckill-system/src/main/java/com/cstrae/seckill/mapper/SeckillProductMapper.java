package com.cstrae.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cstrae.seckill.entity.SeckillProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillProductMapper extends BaseMapper<SeckillProduct> {

    @Update("UPDATE seckill_product SET available_stock = available_stock - 1, version = version + 1 " +
            "WHERE id = #{id} AND available_stock > 0 AND version = #{version}")
    int decreaseStock(@Param("id") Long id, @Param("version") Integer version);
}
