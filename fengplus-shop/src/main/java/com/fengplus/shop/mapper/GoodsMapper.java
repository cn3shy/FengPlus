package com.fengplus.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.shop.entity.Goods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface GoodsMapper extends BaseMapper<Goods> {

    Goods selectByIdForUpdate(@Param("id") Long id);

    List<Goods> selectEligibleGachaForUpdate();
}
