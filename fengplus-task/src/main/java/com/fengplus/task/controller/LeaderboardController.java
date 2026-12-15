package com.fengplus.task.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.task.dto.LeaderboardEntry;
import com.fengplus.task.dto.LeaderboardResponse;
import com.fengplus.task.service.LeaderboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/points")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping("/leaderboard")
    public ApiResponse<LeaderboardResponse> leaderboard() {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = leaderboardService.getLeaderboard(userId);
        List<LeaderboardEntry> items = new ArrayList<>();
        if (data.get("items") instanceof List<?> rows) {
            for (Object raw : rows) {
                if (raw instanceof Map<?, ?> row) {
                    items.add(LeaderboardEntry.from(row));
                }
            }
        }
        LeaderboardEntry me = data.get("me") instanceof Map<?, ?> row
                ? LeaderboardEntry.from(row) : null;
        long totalUsers = data.get("totalUsers") instanceof Number number
                ? number.longValue() : 0L;
        return ApiResponse.ok(new LeaderboardResponse(items, me, totalUsers));
    }
}
