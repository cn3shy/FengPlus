package com.fengplus.task.dto;

import java.util.List;

public record LeaderboardResponse(
        List<LeaderboardEntry> items,
        LeaderboardEntry me,
        long totalUsers
) {
}
