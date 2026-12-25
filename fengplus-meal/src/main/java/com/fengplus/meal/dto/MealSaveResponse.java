package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.util.List;

public record MealSaveResponse(
        Long id,
        String mealType,
        boolean isBackfill,
        int totalCalorie,
        BigDecimal totalCost,
        int pointsEarned,
        int revokedPoints,
        List<String> completedTasks,
        List<String> revokedTasks
) {
}
