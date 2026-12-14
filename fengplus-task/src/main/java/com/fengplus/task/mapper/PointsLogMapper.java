package com.fengplus.task.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fengplus.task.entity.PointsLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface PointsLogMapper extends BaseMapper<PointsLog> {

    List<Map<String, Object>> selectLogsPage(@Param("userId") Long userId,
                                             @Param("offset") int offset,
                                             @Param("size") int size);
}
