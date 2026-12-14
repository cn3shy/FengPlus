package com.fengplus.meal.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public record MealItemView(
        String name,
        String portion,
        Integer calorie,
        BigDecimal price
) {

    public static MealItemView from(Map<?, ?> map) {
        return new MealItemView(
                stringValue(map.get("name")),
                stringValue(map.get("portion")),
                intValue(map.get("calorie")),
                money(map.get("price"))
        );
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static BigDecimal money(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
