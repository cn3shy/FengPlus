package com.fengplus.task.dto;

public record PointsLogItem(
        Long id,
        Integer changeValue,
        Integer balanceAfter,
        String bizType,
        Long bizId,
        String remark,
        String createdAt
) {
}
