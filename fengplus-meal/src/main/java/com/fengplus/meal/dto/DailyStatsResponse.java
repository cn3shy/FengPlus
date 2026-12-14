package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.util.List;

public record DailyStatsResponse(
        String date,
        int totalCalorie,
        BigDecimal totalCost,
        long mealCount,
        int streakDays,
        List<MealTypeStat> mealTypes
) {
}
