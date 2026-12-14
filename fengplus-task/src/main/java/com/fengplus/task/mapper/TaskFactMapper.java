package com.fengplus.task.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface TaskFactMapper {

    List<String> selectMealTypesByDate(@Param("userId") Long userId,
                                       @Param("date") String date);

    List<Map<String, Object>> selectDistinctMealFactsByUser(@Param("userId") Long userId);
}
