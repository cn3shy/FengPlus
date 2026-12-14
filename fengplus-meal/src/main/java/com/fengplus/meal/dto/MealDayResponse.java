package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.util.List;

public record MealDayResponse(
        String date,
        int totalCalorie,
        BigDecimal totalCost,
        int mealCount,
        List<MealView> meals
) {
}
