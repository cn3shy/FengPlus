package com.fengplus.shop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GachaDrawRequest(
        @NotBlank(message = "祈愿请求标识不能为空")
        @Size(max = 64, message = "祈愿请求标识过长")
        String requestId
) {
}
