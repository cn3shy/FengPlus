package com.fengplus.task.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdjustPointsRequest(
        @NotNull(message = "用户不能为空") Long userId,
        @NotNull(message = "变动数量不能为空") Integer changeValue,
        @Size(max = 128, message = "备注过长") String remark
) {
}
