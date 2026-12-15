package com.fengplus.system.dto;

public record MeResponse(
        Long id,
        String username,
        String nickname,
        String avatarUrl,
        String email,
        java.util.List<String> roles,
        boolean isAdmin,
        String status,
        Integer streakDays
) {
}
