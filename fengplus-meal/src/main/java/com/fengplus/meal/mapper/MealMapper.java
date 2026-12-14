package com.fengplus.meal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.meal.entity.Meal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface MealMapper extends BaseMapper<Meal> {

    Map<String, Object> sumRange(@Param("userId") Long userId,
                                 @Param("start") LocalDate start,
                                 @Param("end") LocalDate end);

    List<Map<String, Object>> sumByDay(@Param("userId") Long userId,
                                       @Param("start") LocalDate start,
                                       @Param("end") LocalDate end);

    List<Map<String, Object>> sumByMealType(@Param("userId") Long userId,
                                            @Param("date") LocalDate date);
}
