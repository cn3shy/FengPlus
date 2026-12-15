package com.fengplus.meal.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface MealService {

    Map<String, Object> getDay(Long userId, LocalDate date);

    Map<String, Object> create(Long userId, Map<String, Object> data);

    Map<String, Object> update(Long userId, Long mealId, Map<String, Object> data);

    void delete(Long userId, Long mealId);

    Map<String, Object> estimate(Long userId, List<Long> fileIds);
}
