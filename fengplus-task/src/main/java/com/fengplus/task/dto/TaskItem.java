package com.fengplus.task.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public record TaskItem(
        Long id,
        String name,
        String triggerType,
        String mealType,
        Map<String, String> mealRules,
        Map<String, Object> ruleConfig,
        String settlementMode,
        boolean allowBackfill,
        Integer targetValue,
        Integer reward,
        String repeatType,
        String status,
        Integer sortNo,
        boolean completedToday,
        boolean pendingSettlement,
        int todayCount,
        long totalCompleted,
        int streakDays,
        String createdAt,
        String updatedAt
) {

    public static TaskItem from(Map<String, Object> map) {
        return new TaskItem(
                longValue(map.get("id")),
                stringValue(map.get("name")),
                stringValue(map.get("triggerType")),
                stringValue(map.get("mealType")),
                stringMap(map.get("mealRules")),
                objectMap(map.get("ruleConfig")),
                stringValue(map.get("settlementMode")),
                Boolean.TRUE.equals(map.get("allowBackfill")),
                intValue(map.get("targetValue")),
                intValue(map.get("reward")),
                stringValue(map.get("repeatType")),
                stringValue(map.get("status")),
                intValue(map.get("sortNo")),
                Boolean.TRUE.equals(map.get("completedToday")),
                Boolean.TRUE.equals(map.get("pendingSettlement")),
                intValue(map.get("todayCount")),
                longValueOrZero(map.get("totalCompleted")),
                intValue(map.get("streakDays")),
                stringValue(map.get("createdAt")),
                stringValue(map.get("updatedAt"))
        );
    }

    private static Map<String, String> stringMap(Object value) {
        Map<String, String> result = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                result.put(String.valueOf(entry.getKey()),
                        entry.getValue() == null ? null : String.valueOf(entry.getValue()));
            }
        }
        return result;
    }

    private static Map<String, Object> objectMap(Object value) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    result.put(String.valueOf(entry.getKey()), entry.getValue());
                }
            }
        }
        return result;
    }

    private static Long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static long longValueOrZero(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static Integer intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
