package com.fengplus.meal.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.meal.dto.AiUsageItem;
import com.fengplus.meal.dto.AiUsageResponse;
import com.fengplus.meal.dto.AiUsageSummary;
import com.fengplus.meal.service.AiEstimateService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/ai-usage")
public class AdminAiUsageController {

    private final AiEstimateService aiEstimateService;

    public AdminAiUsageController(AiEstimateService aiEstimateService) {
        this.aiEstimateService = aiEstimateService;
    }

    @GetMapping
    public ApiResponse<AiUsageResponse> usage(
            @RequestParam(required = false, defaultValue = "20") int limit) {
        Map<String, Object> data = aiEstimateService.adminUsage(limit);
        Map<?, ?> summaryMap = data.get("summary") instanceof Map<?, ?> map ? map : Map.of();
        AiUsageSummary summary = new AiUsageSummary(
                longValue(summaryMap.get("totalCalls")),
                longValue(summaryMap.get("successCount")),
                longValue(summaryMap.get("failCount")),
                longValue(summaryMap.get("totalPromptTokens")),
                longValue(summaryMap.get("totalCompletionTokens")),
                longValue(summaryMap.get("totalTokens")),
                longValue(summaryMap.get("todayCalls"))
        );
        List<AiUsageItem> recent = new ArrayList<>();
        if (data.get("recent") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> map) {
                    recent.add(new AiUsageItem(
                            longValueOrNull(map.get("id")),
                            longValueOrNull(map.get("userId")),
                            stringValue(map.get("username")),
                            stringValue(map.get("nickname")),
                            stringValue(map.get("model")),
                            intValue(map.get("promptTokens")),
                            intValue(map.get("completionTokens")),
                            intValue(map.get("totalTokens")),
                            Boolean.TRUE.equals(map.get("success")),
                            stringValue(map.get("errorMessage")),
                            stringValue(map.get("createdAt"))
                    ));
                }
            }
        }
        return ApiResponse.ok(new AiUsageResponse(summary, recent));
    }

    private static long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static Long longValueOrNull(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
