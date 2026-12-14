package com.fengplus.meal.dto;

import java.math.BigDecimal;

public record MealTypeStat(
        String mealType,
        int calorie,
        BigDecimal cost,
        long mealCount
) {
}
