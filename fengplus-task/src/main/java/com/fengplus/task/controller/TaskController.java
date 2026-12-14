package com.fengplus.task.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.task.dto.TaskItem;
import com.fengplus.task.dto.TasksResponse;
import com.fengplus.task.service.TaskService;
import com.fengplus.system.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;
    private final UserService userService;

    public TaskController(TaskService taskService, UserService userService) {
        this.taskService = taskService;
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<TasksResponse> list() {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> user = userService.findAuthUser(userId);
        int streakDays = user != null && user.get("streakDays") instanceof Number number
                ? number.intValue() : 0;
        List<Map<String, Object>> rows = taskService.listUserTasks(userId, streakDays);
        List<TaskItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            items.add(TaskItem.from(row));
        }
        return ApiResponse.ok(new TasksResponse(streakDays, items));
    }
}
