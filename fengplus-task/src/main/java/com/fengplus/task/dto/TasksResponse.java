package com.fengplus.task.dto;

import java.util.List;

public record TasksResponse(int streakDays, List<TaskItem> tasks) {
}
