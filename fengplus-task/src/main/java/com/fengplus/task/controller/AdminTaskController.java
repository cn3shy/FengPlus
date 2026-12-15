package com.fengplus.task.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.task.dto.TaskItem;
import com.fengplus.task.dto.TaskRequest;
import com.fengplus.task.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/tasks")
public class AdminTaskController {

    private final TaskService taskService;

    public AdminTaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public ApiResponse<List<TaskItem>> list() {
        List<TaskItem> items = new ArrayList<>();
        for (Map<String, Object> row : taskService.listAllTasks()) {
            items.add(TaskItem.from(row));
        }
        return ApiResponse.ok(items);
    }

    @PostMapping
    public ApiResponse<TaskItem> create(@Valid @RequestBody TaskRequest request) {
        Map<String, Object> result = taskService.createTask(toMap(request));
        return ApiResponse.ok(TaskItem.from(result));
    }

    @PutMapping("/{id}")
    public ApiResponse<TaskItem> update(@PathVariable Long id,
                                        @Valid @RequestBody TaskRequest request) {
        Map<String, Object> result = taskService.updateTask(id, toMap(request));
        return ApiResponse.ok(TaskItem.from(result));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        taskService.deleteTask(id);
        return ApiResponse.ok();
    }

    private static Map<String, Object> toMap(TaskRequest request) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", request.name());
        map.put("triggerType", request.triggerType());
        map.put("mealType", request.mealType());
        map.put("mealRules", request.mealRules());
        map.put("ruleConfig", request.ruleConfig());
        map.put("settlementMode", request.settlementMode());
        map.put("allowBackfill", request.allowBackfill());
        map.put("targetValue", request.targetValue());
        map.put("reward", request.reward());
        map.put("repeatType", request.repeatType());
        map.put("status", request.status());
        map.put("sortNo", request.sortNo());
        return map;
    }
}
