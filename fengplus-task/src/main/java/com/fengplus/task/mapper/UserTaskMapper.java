package com.fengplus.task.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.task.entity.UserTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserTaskMapper extends BaseMapper<UserTask> {

    List<Map<String, Object>> countByTaskForUser(@Param("userId") Long userId);

    List<Map<String, Object>> countTodayByTaskForUser(@Param("userId") Long userId,
                                                      @Param("date") String date);
}
