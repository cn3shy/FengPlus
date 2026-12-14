package com.fengplus.shop.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateOrderStatusRequest(@NotBlank(message = "订单状态不能为空") String status) {
}
