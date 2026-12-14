package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.util.List;

public record MealSaveResponse(
        Long id,
        int totalCalorie,
        BigDecimal totalCost,
        int pointsEarned,
        List<String> completedTasks
) {
}
