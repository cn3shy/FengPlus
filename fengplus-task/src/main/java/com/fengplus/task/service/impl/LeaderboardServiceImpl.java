package com.fengplus.task.service.impl;

import com.fengplus.task.mapper.LeaderboardMapper;
import com.fengplus.task.service.LeaderboardService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LeaderboardServiceImpl implements LeaderboardService {

    private static final int TOP_LIMIT = 50;

    private final LeaderboardMapper leaderboardMapper;

    public LeaderboardServiceImpl(LeaderboardMapper leaderboardMapper) {
        this.leaderboardMapper = leaderboardMapper;
    }

    @Override
    public Map<String, Object> getLeaderboard(Long userId) {
        List<Map<String, Object>> items = leaderboardMapper.selectTopEntries(TOP_LIMIT);
        Map<String, Object> me = leaderboardMapper.selectUserRank(userId);
        long totalUsers = leaderboardMapper.countOrdinaryUsers();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("me", me);
        result.put("totalUsers", totalUsers);
        return result;
    }
}
