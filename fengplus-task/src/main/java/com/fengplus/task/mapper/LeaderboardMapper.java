package com.fengplus.task.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface LeaderboardMapper {

    List<Map<String, Object>> selectTopEntries(@Param("limit") int limit);

    Map<String, Object> selectUserRank(@Param("userId") Long userId);

    long countOrdinaryUsers();
}
