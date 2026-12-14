package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.util.List;

public record MonthlyStatsResponse(
        String month,
        String startDate,
        String endDate,
        int totalCalorie,
        BigDecimal totalCost,
        long mealCount,
        int streakDays,
        List<DayStat> days
) {
}
