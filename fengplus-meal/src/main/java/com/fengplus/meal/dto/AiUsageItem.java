package com.fengplus.meal.dto;

public record AiUsageItem(
        Long id,
        Long userId,
        String username,
        String nickname,
        String model,
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens,
        boolean success,
        String errorMessage,
        String createdAt
) {
}
