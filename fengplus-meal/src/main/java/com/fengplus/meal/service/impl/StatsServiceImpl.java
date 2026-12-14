package com.fengplus.meal.service.impl;

import com.fengplus.meal.entity.Meal;
import com.fengplus.meal.mapper.MealMapper;
import com.fengplus.meal.service.StatsService;
import com.fengplus.system.service.UserService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsServiceImpl implements StatsService {

    private final MealMapper mealMapper;
    private final UserService userService;

    public StatsServiceImpl(MealMapper mealMapper, UserService userService) {
        this.mealMapper = mealMapper;
        this.userService = userService;
    }

    @Override
    public Map<String, Object> daily(Long userId, LocalDate date) {
        LocalDate target = date == null ? LocalDate.now() : date;
        Map<String, Object> sum = mealMapper.sumRange(userId, target, target);
        List<Map<String, Object>> mealTypes = new ArrayList<>();
        for (Map<String, Object> row : mealMapper.sumByMealType(userId, target)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("mealType", row.get("mealType"));
            item.put("calorie", intValue(row.get("calorie")));
            item.put("cost", money(row.get("cost")));
            item.put("mealCount", longValue(row.get("mealCount")));
            mealTypes.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", target.toString());
        result.put("totalCalorie", intValue(sum.get("totalCalorie")));
        result.put("totalCost", money(sum.get("totalCost")));
        result.put("mealCount", longValue(sum.get("mealCount")));
        result.put("streakDays", streakDays(userId));
        result.put("mealTypes", mealTypes);
        return result;
    }

    @Override
    public Map<String, Object> weekly(Long userId, LocalDate date) {
        LocalDate anchor = date == null ? LocalDate.now() : date;
        LocalDate start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = start.plusDays(6);
        Map<String, Object> sum = mealMapper.sumRange(userId, start, end);
        Map<String, Map<String, Object>> byDate = new HashMap<>();
        for (Map<String, Object> row : mealMapper.sumByDay(userId, start, end)) {
            byDate.put(String.valueOf(row.get("date")), row);
        }
        List<Map<String, Object>> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = start.plusDays(i);
            Map<String, Object> row = byDate.get(day.toString());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", day.toString());
            item.put("calorie", row == null ? 0 : intValue(row.get("calorie")));
            item.put("cost", row == null ? zeroMoney() : money(row.get("cost")));
            item.put("mealCount", row == null ? 0L : longValue(row.get("mealCount")));
            days.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("startDate", start.toString());
        result.put("endDate", end.toString());
        result.put("totalCalorie", intValue(sum.get("totalCalorie")));
        result.put("totalCost", money(sum.get("totalCost")));
        result.put("mealCount", longValue(sum.get("mealCount")));
        result.put("streakDays", streakDays(userId));
        result.put("days", days);
        return result;
    }

    @Override
    public Map<String, Object> monthly(Long userId, YearMonth month) {
        YearMonth target = month == null ? YearMonth.now() : month;
        LocalDate start = target.atDay(1);
        LocalDate end = target.atEndOfMonth();
        Map<String, Object> sum = mealMapper.sumRange(userId, start, end);
        Map<String, Map<String, Object>> byDate = new HashMap<>();
        for (Map<String, Object> row : mealMapper.sumByDay(userId, start, end)) {
            byDate.put(String.valueOf(row.get("date")), row);
        }
        List<Map<String, Object>> days = new ArrayList<>();
        for (int dayOfMonth = 1; dayOfMonth <= target.lengthOfMonth(); dayOfMonth++) {
            LocalDate day = target.atDay(dayOfMonth);
            Map<String, Object> row = byDate.get(day.toString());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", day.toString());
            item.put("calorie", row == null ? 0 : intValue(row.get("calorie")));
            item.put("cost", row == null ? zeroMoney() : money(row.get("cost")));
            item.put("mealCount", row == null ? 0L : longValue(row.get("mealCount")));
            days.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("month", target.toString());
        result.put("startDate", start.toString());
        result.put("endDate", end.toString());
        result.put("totalCalorie", intValue(sum.get("totalCalorie")));
        result.put("totalCost", money(sum.get("totalCost")));
        result.put("mealCount", longValue(sum.get("mealCount")));
        result.put("streakDays", streakDays(userId));
        result.put("days", days);
        return result;
    }

    private int streakDays(Long userId) {
        Map<String, Object> user = userService.findAuthUser(userId);
        return user != null && user.get("streakDays") instanceof Number number
                ? number.intValue() : 0;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static BigDecimal money(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        return zeroMoney();
    }

    private static BigDecimal zeroMoney() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
