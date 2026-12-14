package com.fengplus.system.dto;

import java.util.List;

public record AdminUserPageResponse(
        List<AdminUserItem> items,
        long total,
        int page,
        int size
) {
}
