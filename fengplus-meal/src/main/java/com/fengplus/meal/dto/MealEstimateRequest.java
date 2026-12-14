package com.fengplus.meal.dto;

import jakarta.validation.constraints.NotNull;

public record MealEstimateRequest(@NotNull(message = "请先上传图片") Long fileId) {
}
