package com.fengplus.task.service;

import java.util.Map;

public interface LeaderboardService {

    Map<String, Object> getLeaderboard(Long userId);
}
