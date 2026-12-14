package com.fengplus.meal.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.meal.dto.DailyStatsResponse;
import com.fengplus.meal.dto.DayStat;
import com.fengplus.meal.dto.MealTypeStat;
import com.fengplus.meal.dto.MonthlyStatsResponse;
import com.fengplus.meal.dto.WeeklyStatsResponse;
import com.fengplus.meal.service.StatsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/daily")
    public ApiResponse<DailyStatsResponse> daily(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = statsService.daily(userId, date == null ? LocalDate.now() : date);
        List<MealTypeStat> mealTypes = new ArrayList<>();
        if (data.get("mealTypes") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> map) {
                    mealTypes.add(new MealTypeStat(
                            stringValue(map.get("mealType")),
                            intValue(map.get("calorie")),
                            money(map.get("cost")),
                            longValue(map.get("mealCount"))
                    ));
                }
            }
        }
        DailyStatsResponse response = new DailyStatsResponse(
                stringValue(data.get("date")),
                intValue(data.get("totalCalorie")),
                money(data.get("totalCost")),
                longValue(data.get("mealCount")),
                intValue(data.get("streakDays")),
                mealTypes
        );
        return ApiResponse.ok(response);
    }

    @GetMapping("/weekly")
    public ApiResponse<WeeklyStatsResponse> weekly(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = statsService.weekly(userId, date == null ? LocalDate.now() : date);
        WeeklyStatsResponse response = new WeeklyStatsResponse(
                stringValue(data.get("startDate")),
                stringValue(data.get("endDate")),
                intValue(data.get("totalCalorie")),
                money(data.get("totalCost")),
                longValue(data.get("mealCount")),
                intValue(data.get("streakDays")),
                toDayStats(data.get("days"))
        );
        return ApiResponse.ok(response);
    }

    @GetMapping("/monthly")
    public ApiResponse<MonthlyStatsResponse> monthly(
            @RequestParam(required = false) String month) {
        Long userId = AuthContext.requireUserId();
        YearMonth target;
        if (month == null || month.isBlank()) {
            target = YearMonth.now();
        } else {
            try {
                target = YearMonth.parse(month.trim());
            } catch (DateTimeParseException exception) {
                throw BusinessException.badRequest("月份格式不正确，应为 yyyy-MM");
            }
        }
        Map<String, Object> data = statsService.monthly(userId, target);
        MonthlyStatsResponse response = new MonthlyStatsResponse(
                stringValue(data.get("month")),
                stringValue(data.get("startDate")),
                stringValue(data.get("endDate")),
                intValue(data.get("totalCalorie")),
                money(data.get("totalCost")),
                longValue(data.get("mealCount")),
                intValue(data.get("streakDays")),
                toDayStats(data.get("days"))
        );
        return ApiResponse.ok(response);
    }

    private static List<DayStat> toDayStats(Object value) {
        List<DayStat> days = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> map) {
                    days.add(new DayStat(
                            stringValue(map.get("date")),
                            intValue(map.get("calorie")),
                            money(map.get("cost")),
                            longValue(map.get("mealCount"))
                    ));
                }
            }
        }
        return days;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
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
