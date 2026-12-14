package com.fengplus.task.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.task.entity.PointsAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PointsAccountMapper extends BaseMapper<PointsAccount> {

    int insertIgnore(@Param("userId") Long userId);

    PointsAccount selectForUpdate(@Param("userId") Long userId);
}
