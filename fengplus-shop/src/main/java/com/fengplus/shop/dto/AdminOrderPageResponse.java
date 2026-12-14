package com.fengplus.shop.dto;

import java.util.List;

public record AdminOrderPageResponse(
        List<AdminOrderItem> items,
        long total,
        int page,
        int size
) {
}
