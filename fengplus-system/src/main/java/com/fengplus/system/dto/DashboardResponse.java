package com.fengplus.system.dto;

import java.math.BigDecimal;

public record DashboardResponse(
        long userCount,
        long mealCount,
        long todayMealCount,
        long todayCalorie,
        BigDecimal todayCost
) {
}
