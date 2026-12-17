package com.fengplus.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.shop.entity.GachaDraw;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface GachaDrawMapper extends BaseMapper<GachaDraw> {

    int insertIgnore(GachaDraw draw);

    GachaDraw selectByRequestForUpdate(@Param("userId") Long userId,
                                       @Param("requestId") String requestId);
}
