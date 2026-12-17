package com.fengplus.shop.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GoodsRequest(
        @NotBlank(message = "商品名称不能为空") @Size(max = 64, message = "商品名称过长") String name,
        @Size(max = 512, message = "商品说明过长") String description,
        @Size(max = 512, message = "图片地址过长") String imageUrl,
        @NotNull(message = "所需小蜜蜂数量不能为空")
        @Min(value = 1, message = "所需小蜜蜂数量必须大于 0") Integer price,
        @NotNull(message = "库存不能为空")
        @Min(value = -1, message = "库存不能小于 -1") Integer stock,
        @Min(value = 0, message = "祈愿权重不能小于 0")
        @Max(value = 1000000, message = "祈愿权重不能超过 1000000") Integer drawWeight,
        String status
) {
}
