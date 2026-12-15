package com.fengplus.task.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record TaskRequest(
        @NotBlank(message = "任务名称不能为空") @Size(max = 64, message = "任务名称过长") String name,
        @NotBlank(message = "触发类型不能为空") String triggerType,
        String mealType,
        Map<String, String> mealRules,
        Map<String, Object> ruleConfig,
        String settlementMode,
        Boolean allowBackfill,
        Integer targetValue,
        @NotNull(message = "奖励数量不能为空") @Min(value = 1, message = "奖励数量必须大于 0") Integer reward,
        @NotBlank(message = "重复方式不能为空") String repeatType,
        String status,
        Integer sortNo
) {
}
