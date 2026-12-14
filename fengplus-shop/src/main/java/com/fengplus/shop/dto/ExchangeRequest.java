package com.fengplus.shop.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExchangeRequest(
        @NotNull(message = "商品不能为空") Long goodsId,
        @Size(max = 255, message = "备注过长") String remark
) {
}
