package com.fengplus.meal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.meal.entity.AiUsage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AiUsageMapper extends BaseMapper<AiUsage> {

    Map<String, Object> selectSummary();

    List<Map<String, Object>> selectRecent(@Param("limit") int limit);
}
