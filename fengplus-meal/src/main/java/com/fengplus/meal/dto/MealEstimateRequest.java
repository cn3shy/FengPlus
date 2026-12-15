package com.fengplus.meal.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record MealEstimateRequest(@NotEmpty(message = "请先上传图片") List<Long> fileIds) {
}
