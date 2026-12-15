package com.fengplus.task.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface TaskService {

    Map<String, Object> handleMealChange(Long userId, List<LocalDate> affectedDates,
                                         LocalDate mealDate, int streakDays);

    void settleDailyTasks();

    List<Map<String, Object>> listUserTasks(Long userId, int streakDays);

    List<Map<String, Object>> listAllTasks();

    Map<String, Object> createTask(Map<String, Object> data);

    Map<String, Object> updateTask(Long id, Map<String, Object> data);

    void deleteTask(Long id);
}
