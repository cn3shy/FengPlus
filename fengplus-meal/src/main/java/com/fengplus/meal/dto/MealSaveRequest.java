package com.fengplus.meal.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record MealSaveRequest(
        @NotBlank(message = "用餐日期不能为空") String mealDate,
        @NotBlank(message = "用餐类型不能为空") String mealType,
        String mealTime,
        @Size(max = 255, message = "备注不能超过 255 个字符") String remark,
        @NotEmpty(message = "请至少添加一道菜品") @Valid List<MealItemRequest> items,
        List<Long> imageIds
) {
}
