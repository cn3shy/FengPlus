package com.fengplus.task.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface TaskFactMapper {

    List<Map<String, Object>> selectMealFactsByUser(@Param("userId") Long userId);

    List<Long> selectUserIdsWithFactsBefore(@Param("date") LocalDate date);
}
