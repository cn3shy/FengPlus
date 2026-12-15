package com.fengplus.system.dto;

public record AdminUserItem(
        Long id,
        String username,
        String nickname,
        String avatarUrl,
        String email,
        java.util.List<String> roles,
        boolean isAdmin,
        String status,
        Integer streakDays,
        Integer balance,
        String createdAt
) {
}
