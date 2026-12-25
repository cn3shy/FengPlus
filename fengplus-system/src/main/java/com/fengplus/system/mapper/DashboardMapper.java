package com.fengplus.system.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface DashboardMapper {

    Map<String, Object> selectDashboard();

    LocalDate selectLastRecordDate(@Param("userId") Long userId,
                                   @Param("today") LocalDate today);

    int selectStreakDays(@Param("userId") Long userId,
                         @Param("today") LocalDate today);

    List<Long> selectUserIds();
}
