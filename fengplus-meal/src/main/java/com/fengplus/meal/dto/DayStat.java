package com.fengplus.meal.dto;

import java.math.BigDecimal;

public record DayStat(
        String date,
        int calorie,
        BigDecimal cost,
        long mealCount
) {
}
