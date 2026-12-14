package com.fengplus.task.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskFactMapper {

    List<String> selectMealTypesByDate(@Param("userId") Long userId,
                                       @Param("date") String date);
}
