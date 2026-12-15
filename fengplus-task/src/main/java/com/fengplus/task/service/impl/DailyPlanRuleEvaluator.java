package com.fengplus.task.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class DailyPlanRuleEvaluator {

    private static final List<String> MEAL_TYPE_ORDER =
            List.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");

    private DailyPlanRuleEvaluator() {
    }

    static boolean isSatisfied(Set<String> recordedTypes, BigDecimal dailyCost,
                               Map<String, String> mealRules, Map<String, Object> config) {
        if (recordedTypes == null || recordedTypes.isEmpty()) {
            return false;
        }
        for (String recordedType : recordedTypes) {
            if (mealRules == null
                    || "FORBIDDEN".equals(mealRules.getOrDefault(recordedType, "FORBIDDEN"))) {
                return false;
            }
        }
        for (String type : MEAL_TYPE_ORDER) {
            if (mealRules != null
                    && "REQUIRED".equals(mealRules.get(type))
                    && !recordedTypes.contains(type)) {
                return false;
            }
        }

        BigDecimal dailyLimit = decimalValue(config == null ? null : config.get("dailyLimit"));
        BigDecimal remainingAmount =
                decimalValue(config == null ? null : config.get("remainingAmount"));
        String operator = config == null || config.get("remainingOperator") == null
                ? "" : String.valueOf(config.get("remainingOperator")).trim().toUpperCase();
        if (dailyLimit == null || dailyLimit.signum() <= 0
                || remainingAmount == null || remainingAmount.signum() < 0) {
            return false;
        }

        BigDecimal spent = dailyCost == null ? BigDecimal.ZERO : dailyCost;
        BigDecimal remaining = dailyLimit.subtract(spent);
        int comparison = remaining.compareTo(remainingAmount);
        return switch (operator) {
            case "GTE" -> comparison >= 0;
            case "EQ" -> comparison == 0;
            case "LTE" -> comparison <= 0;
            default -> false;
        };
    }

    private static BigDecimal decimalValue(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return new BigDecimal(text.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
