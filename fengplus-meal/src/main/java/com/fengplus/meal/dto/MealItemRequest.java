package com.fengplus.meal.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MealItemRequest(
        @NotBlank(message = "菜品名称不能为空") @Size(max = 64, message = "菜品名称过长") String name,
        @Size(max = 64, message = "分量描述过长") String portion,
        @NotNull(message = "热量不能为空") @Min(value = 0, message = "热量不能为负数") Integer calorie,
        @NotNull(message = "价格不能为空") @DecimalMin(value = "0", message = "价格不能为负数") BigDecimal price
) {
}
