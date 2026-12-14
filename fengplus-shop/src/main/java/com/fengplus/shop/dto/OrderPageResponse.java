package com.fengplus.shop.dto;

import java.util.List;

public record OrderPageResponse(
        List<OrderItem> items,
        long total,
        int page,
        int size
) {
}
