package com.fengplus.meal.dto;

public record AiUsageSummary(
        long totalCalls,
        long successCount,
        long failCount,
        long totalPromptTokens,
        long totalCompletionTokens,
        long totalTokens,
        long todayCalls
) {
}
