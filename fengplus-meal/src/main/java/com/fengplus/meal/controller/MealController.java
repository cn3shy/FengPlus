package com.fengplus.meal.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.meal.dto.EstimateResponse;
import com.fengplus.meal.dto.MealDayResponse;
import com.fengplus.meal.dto.MealEstimateRequest;
import com.fengplus.meal.dto.MealImageView;
import com.fengplus.meal.dto.MealItemRequest;
import com.fengplus.meal.dto.MealItemView;
import com.fengplus.meal.dto.MealSaveRequest;
import com.fengplus.meal.dto.MealSaveResponse;
import com.fengplus.meal.dto.MealView;
import com.fengplus.meal.service.MealService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/meals")
public class MealController {

    private final MealService mealService;

    public MealController(MealService mealService) {
        this.mealService = mealService;
    }

    @GetMapping
    public ApiResponse<MealDayResponse> day(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = mealService.getDay(userId, date == null ? LocalDate.now() : date);
        List<MealView> meals = new ArrayList<>();
        if (data.get("meals") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> map) {
                    meals.add(toMealView(castMap(map)));
                }
            }
        }
        MealDayResponse response = new MealDayResponse(
                stringValue(data.get("date")),
                intValue(data.get("totalCalorie")),
                money(data.get("totalCost")),
                intValue(data.get("mealCount")),
                meals
        );
        return ApiResponse.ok(response);
    }

    @PostMapping
    public ApiResponse<MealSaveResponse> create(@Valid @RequestBody MealSaveRequest request) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> result = mealService.create(userId, toDataMap(request));
        return ApiResponse.ok(toSaveResponse(result));
    }

    @PutMapping("/{id}")
    public ApiResponse<MealSaveResponse> update(@PathVariable Long id,
                                                @Valid @RequestBody MealSaveRequest request) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> result = mealService.update(userId, id, toDataMap(request));
        return ApiResponse.ok(toSaveResponse(result));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        Long userId = AuthContext.requireUserId();
        mealService.delete(userId, id);
        return ApiResponse.ok();
    }

    @PostMapping("/estimate")
    public ApiResponse<EstimateResponse> estimate(@Valid @RequestBody MealEstimateRequest request) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = mealService.estimate(userId, request.fileIds());
        List<MealItemView> items = new ArrayList<>();
        if (data.get("items") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> map) {
                    items.add(MealItemView.from(map));
                }
            }
        }
        EstimateResponse response = new EstimateResponse(
                longValue(data.get("fileId")),
                stringValue(data.get("fileUrl")),
                items,
                intValue(data.get("totalCalorie")),
                money(data.get("totalCost"))
        );
        return ApiResponse.ok(response);
    }

    private static Map<String, Object> toDataMap(MealSaveRequest request) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("mealDate", request.mealDate());
        data.put("mealTime", request.mealTime());
        data.put("remark", request.remark());
        List<Map<String, Object>> items = new ArrayList<>();
        if (request.items() != null) {
            for (MealItemRequest item : request.items()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("name", item.name());
                map.put("portion", item.portion());
                map.put("calorie", item.calorie());
                map.put("price", item.price());
                items.add(map);
            }
        }
        data.put("items", items);
        data.put("imageIds", request.imageIds() == null ? List.of() : request.imageIds());
        return data;
    }

    private static MealSaveResponse toSaveResponse(Map<String, Object> data) {
        List<String> completedTasks = new ArrayList<>();
        if (data.get("completedTasks") instanceof List<?> list) {
            for (Object value : list) {
                completedTasks.add(String.valueOf(value));
            }
        }
        List<String> revokedTasks = new ArrayList<>();
        if (data.get("revokedTasks") instanceof List<?> list) {
            for (Object value : list) {
                revokedTasks.add(String.valueOf(value));
            }
        }
        return new MealSaveResponse(
                longValue(data.get("id")),
                stringValue(data.get("mealType")),
                Boolean.TRUE.equals(data.get("isBackfill")),
                intValue(data.get("totalCalorie")),
                money(data.get("totalCost")),
                intValue(data.get("pointsEarned")),
                intValue(data.get("revokedPoints")),
                completedTasks,
                revokedTasks
        );
    }

    private static MealView toMealView(Map<String, Object> map) {
        List<MealItemView> items = new ArrayList<>();
        if (map.get("items") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> itemMap) {
                    items.add(MealItemView.from(itemMap));
                }
            }
        }
        List<MealImageView> images = new ArrayList<>();
        if (map.get("images") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> imageMap) {
                    images.add(new MealImageView(
                            longValue(imageMap.get("fileId")),
                            stringValue(imageMap.get("url"))
                    ));
                }
            }
        }
        return new MealView(
                longValue(map.get("id")),
                stringValue(map.get("mealType")),
                stringValue(map.get("mealDate")),
                stringValue(map.get("mealTime")),
                Boolean.TRUE.equals(map.get("isBackfill")),
                intValue(map.get("totalCalorie")),
                money(map.get("totalCost")),
                stringValue(map.get("remark")),
                items,
                images
        );
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }

    private static Long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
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
