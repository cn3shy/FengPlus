package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.util.List;

public record EstimateResponse(
        Long fileId,
        String fileUrl,
        List<MealItemView> items,
        int totalCalorie,
        BigDecimal totalCost
) {
}
