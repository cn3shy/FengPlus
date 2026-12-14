package com.fengplus.meal.dto;

import java.util.List;

public record AiUsageResponse(AiUsageSummary summary, List<AiUsageItem> recent) {
}
