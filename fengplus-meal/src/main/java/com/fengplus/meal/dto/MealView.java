package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.util.List;

public record MealView(
        Long id,
        String mealType,
        String mealDate,
        String mealTime,
        boolean isBackfill,
        int totalCalorie,
        BigDecimal totalCost,
        String remark,
        List<MealItemView> items,
        List<MealImageView> images
) {
}
