package com.fengplus.task.dto;

import java.util.List;

public record PointsLogPageResponse(
        List<PointsLogItem> items,
        long total,
        int page,
        int size
) {
}
