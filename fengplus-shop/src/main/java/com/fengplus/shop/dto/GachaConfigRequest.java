package com.fengplus.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GachaConfigRequest(
        @NotNull(message = "祈愿开关不能为空")
        Boolean enabled,

        @NotNull(message = "单次祈愿消耗不能为空")
        @Min(value = 1, message = "单次祈愿消耗必须大于 0")
        @Max(value = 1000000, message = "单次祈愿消耗不能超过 1000000")
        Integer drawCost
) {
}
