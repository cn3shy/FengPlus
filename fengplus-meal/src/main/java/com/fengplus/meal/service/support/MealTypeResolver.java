package com.fengplus.meal.service.support;

import java.time.LocalTime;

public final class MealTypeResolver {

    private static final LocalTime BREAKFAST_START = LocalTime.of(5, 0);
    private static final LocalTime LUNCH_START = LocalTime.of(11, 0);
    private static final LocalTime DINNER_START = LocalTime.of(17, 0);

    private MealTypeResolver() {
    }

    public static String resolve(LocalTime mealTime) {
        if (!mealTime.isBefore(BREAKFAST_START) && mealTime.isBefore(LUNCH_START)) {
            return "BREAKFAST";
        }
        if (!mealTime.isBefore(LUNCH_START) && mealTime.isBefore(DINNER_START)) {
            return "LUNCH";
        }
        return "DINNER";
    }
}
