package com.fengplus.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.shop.entity.GachaConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GachaConfigMapper extends BaseMapper<GachaConfig> {

    int insertDefault();

    GachaConfig selectSingletonForUpdate();
}
