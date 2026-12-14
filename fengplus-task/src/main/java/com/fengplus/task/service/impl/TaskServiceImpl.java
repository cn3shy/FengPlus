package com.fengplus.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.task.entity.Task;
import com.fengplus.task.entity.UserTask;
import com.fengplus.task.mapper.TaskFactMapper;
import com.fengplus.task.mapper.TaskMapper;
import com.fengplus.task.mapper.UserTaskMapper;
import com.fengplus.task.service.PointsService;
import com.fengplus.task.service.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class TaskServiceImpl implements TaskService {

    private static final Set<String> TRIGGER_TYPES = Set.of(
            "RECORD_MEAL", "THREE_MEALS", "STREAK_DAYS", "MEAL_COMBO");
    private static final Set<String> REPEAT_TYPES = Set.of("DAILY_REPEAT", "DAILY_ONCE", "ONCE", "REPEATABLE");
    private static final Set<String> STATUSES = Set.of("ACTIVE", "DISABLED");
    private static final Set<String> MEAL_TYPES = Set.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");
    private static final List<String> MEAL_TYPE_ORDER = List.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");
    private static final Set<String> MEAL_RULES = Set.of("REQUIRED", "OPTIONAL", "FORBIDDEN");

    private final TaskMapper taskMapper;
    private final UserTaskMapper userTaskMapper;
    private final TaskFactMapper taskFactMapper;
    private final PointsService pointsService;

    public TaskServiceImpl(TaskMapper taskMapper, UserTaskMapper userTaskMapper,
                           TaskFactMapper taskFactMapper, PointsService pointsService) {
        this.taskMapper = taskMapper;
        this.userTaskMapper = userTaskMapper;
        this.taskFactMapper = taskFactMapper;
        this.pointsService = pointsService;
    }

    @Override
    @Transactional
    public Map<String, Object> handleMealChange(Long userId, List<LocalDate> affectedDates,
                                                LocalDate mealDate, int streakDays) {
        List<Task> tasks = taskMapper.selectList(new QueryWrapper<Task>()
                .eq("status", "ACTIVE")
                .orderByAsc("sort_no")
                .orderByAsc("id"));
        Map<LocalDate, Set<String>> facts = loadMealFacts(userId);
        Set<LocalDate> dates = new LinkedHashSet<>();
        if (affectedDates != null) {
            for (LocalDate date : affectedDates) {
                if (date != null) {
                    dates.add(date);
                }
            }
        }
        if (mealDate != null) {
            dates.add(mealDate);
        }
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        int awardedPoints = 0;
        int revokedPoints = 0;
        List<String> completedTasks = new ArrayList<>();
        List<String> revokedTasks = new ArrayList<>();

        for (Task task : tasks) {
            if ("STREAK_DAYS".equals(task.getTriggerType())) {
                String periodKey = resolveStreakPeriodKey(task, mealDate, streakDays, today);
                if (periodKey == null) {
                    continue;
                }
                Long exists = userTaskMapper.selectCount(new QueryWrapper<UserTask>()
                        .eq("user_id", userId)
                        .eq("task_id", task.getId())
                        .eq("period_key", periodKey));
                if (exists != null && exists > 0) {
                    continue;
                }
                int reward = task.getReward() == null ? 0 : task.getReward();
                if (reward <= 0) {
                    continue;
                }
                awardTask(userId, task, periodKey, reward, now);
                awardedPoints += reward;
                completedTasks.add(task.getName());
                continue;
            }

            String repeatType = task.getRepeatType() == null ? "ONCE" : task.getRepeatType();
            boolean once = "ONCE".equals(repeatType);
            Set<String> validKeys = new LinkedHashSet<>();
            if (once) {
                if (isOnceSatisfied(task, facts)) {
                    validKeys.add("ONCE");
                }
            } else {
                for (LocalDate date : dates) {
                    validKeys.addAll(validDateKeys(task, repeatType, date,
                            facts.getOrDefault(date, Set.of())));
                }
            }

            List<UserTask> existingRows = userTaskMapper.selectList(new QueryWrapper<UserTask>()
                    .eq("user_id", userId)
                    .eq("task_id", task.getId()));
            Map<String, UserTask> existingByKey = new HashMap<>();
            for (UserTask row : existingRows) {
                existingByKey.put(row.getPeriodKey(), row);
            }
            Set<String> revokedKeys = new HashSet<>();
            for (UserTask row : existingRows) {
                String key = row.getPeriodKey();
                boolean relevant = once ? "ONCE".equals(key) : isKeyForDates(key, dates);
                if (!relevant || validKeys.contains(key)) {
                    continue;
                }
                int reward = row.getReward() == null ? 0 : row.getReward();
                userTaskMapper.deleteById(row.getId());
                revokedKeys.add(key);
                if (reward > 0) {
                    pointsService.change(userId, -reward, "TASK_REVOKE", row.getId(),
                            "任务奖励收回：" + task.getName());
                    revokedPoints += reward;
                    revokedTasks.add(task.getName());
                }
            }
            for (String key : validKeys) {
                if (existingByKey.containsKey(key) && !revokedKeys.contains(key)) {
                    continue;
                }
                int reward = task.getReward() == null ? 0 : task.getReward();
                if (reward <= 0) {
                    continue;
                }
                awardTask(userId, task, key, reward, now);
                awardedPoints += reward;
                completedTasks.add(task.getName());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("awardedPoints", awardedPoints);
        result.put("revokedPoints", revokedPoints);
        result.put("completedTasks", completedTasks);
        result.put("revokedTasks", revokedTasks);
        return result;
    }

    private void awardTask(Long userId, Task task, String periodKey, int reward, LocalDateTime now) {
        UserTask userTask = new UserTask();
        userTask.setUserId(userId);
        userTask.setTaskId(task.getId());
        userTask.setPeriodKey(periodKey);
        userTask.setReward(reward);
        userTask.setCompletedAt(now);
        userTask.setCreatedAt(now);
        userTaskMapper.insert(userTask);
        pointsService.change(userId, reward, "TASK", userTask.getId(),
                "完成任务：" + task.getName());
    }

    private Map<LocalDate, Set<String>> loadMealFacts(Long userId) {
        Map<LocalDate, Set<String>> facts = new HashMap<>();
        for (Map<String, Object> row : taskFactMapper.selectDistinctMealFactsByUser(userId)) {
            Object dateValue = row.get("mealDate");
            Object typeValue = row.get("mealType");
            if (dateValue == null || typeValue == null) {
                continue;
            }
            LocalDate date;
            try {
                date = LocalDate.parse(String.valueOf(dateValue));
            } catch (Exception exception) {
                continue;
            }
            String type = String.valueOf(typeValue);
            if (!MEAL_TYPES.contains(type)) {
                continue;
            }
            facts.computeIfAbsent(date, key -> new HashSet<>()).add(type);
        }
        return facts;
    }

    private boolean isOnceSatisfied(Task task, Map<LocalDate, Set<String>> facts) {
        String triggerType = task.getTriggerType();
        if (triggerType == null) {
            return false;
        }
        return switch (triggerType) {
            case "RECORD_MEAL" -> {
                String requiredMealType = task.getMealType();
                boolean match = false;
                for (Set<String> types : facts.values()) {
                    if (types.isEmpty()) {
                        continue;
                    }
                    if (requiredMealType == null || requiredMealType.isBlank()
                            || types.contains(requiredMealType)) {
                        match = true;
                        break;
                    }
                }
                yield match;
            }
            case "THREE_MEALS" -> {
                boolean match = false;
                for (Set<String> types : facts.values()) {
                    if (hasThreeMeals(types)) {
                        match = true;
                        break;
                    }
                }
                yield match;
            }
            case "MEAL_COMBO" -> {
                Map<String, String> rules = parseStoredMealRules(task.getMealRule());
                boolean match = false;
                for (Set<String> types : facts.values()) {
                    if (isComboSatisfied(types, rules)) {
                        match = true;
                        break;
                    }
                }
                yield match;
            }
            default -> false;
        };
    }

    private Set<String> validDateKeys(Task task, String repeatType, LocalDate date,
                                      Set<String> recordedTypes) {
        Set<String> keys = new LinkedHashSet<>();
        if (recordedTypes == null || recordedTypes.isEmpty()) {
            return keys;
        }
        String dateKey = date.toString();
        String triggerType = task.getTriggerType();
        if (triggerType == null) {
            return keys;
        }
        switch (triggerType) {
            case "RECORD_MEAL" -> {
                String requiredMealType = task.getMealType();
                if ("DAILY_ONCE".equals(repeatType)) {
                    if (requiredMealType == null || requiredMealType.isBlank()
                            || recordedTypes.contains(requiredMealType)) {
                        keys.add(dateKey);
                    }
                } else if (requiredMealType == null || requiredMealType.isBlank()) {
                    for (String type : recordedTypes) {
                        keys.add(dateKey + ":" + type);
                    }
                } else if (recordedTypes.contains(requiredMealType)) {
                    keys.add(dateKey + ":" + requiredMealType);
                }
            }
            case "THREE_MEALS" -> {
                if (hasThreeMeals(recordedTypes)) {
                    keys.add(dateKey);
                }
            }
            case "MEAL_COMBO" -> {
                Map<String, String> rules = parseStoredMealRules(task.getMealRule());
                if (!isComboSatisfied(recordedTypes, rules)) {
                    return keys;
                }
                if ("DAILY_ONCE".equals(repeatType)) {
                    keys.add(dateKey);
                } else {
                    for (String type : recordedTypes) {
                        if (!"FORBIDDEN".equals(rules.getOrDefault(type, "FORBIDDEN"))) {
                            keys.add(dateKey + ":" + type);
                        }
                    }
                }
            }
            default -> {
            }
        }
        return keys;
    }

    private static boolean hasThreeMeals(Set<String> types) {
        return types.contains("BREAKFAST") && types.contains("LUNCH") && types.contains("DINNER");
    }

    private static boolean isComboSatisfied(Set<String> recordedTypes, Map<String, String> rules) {
        if (recordedTypes == null || recordedTypes.isEmpty()) {
            return false;
        }
        for (String recordedType : recordedTypes) {
            if ("FORBIDDEN".equals(rules.getOrDefault(recordedType, "FORBIDDEN"))) {
                return false;
            }
        }
        for (String type : MEAL_TYPE_ORDER) {
            if ("REQUIRED".equals(rules.get(type)) && !recordedTypes.contains(type)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isKeyForDates(String key, Set<LocalDate> dates) {
        if (key == null) {
            return false;
        }
        for (LocalDate date : dates) {
            String prefix = date.toString();
            if (key.equals(prefix) || key.startsWith(prefix + ":")) {
                return true;
            }
        }
        return false;
    }

    private String resolveStreakPeriodKey(Task task, LocalDate mealDate, int streakDays, LocalDate today) {
        if (mealDate == null || !mealDate.equals(today)) {
            return null;
        }
        int target = task.getTargetValue() == null || task.getTargetValue() <= 0
                ? 1 : task.getTargetValue();
        if (streakDays < target) {
            return null;
        }
        String repeatType = task.getRepeatType() == null ? "ONCE" : task.getRepeatType();
        if ("ONCE".equals(repeatType)) {
            return "ONCE";
        }
        if ("REPEATABLE".equals(repeatType)) {
            if (streakDays % target != 0) {
                return null;
            }
            return "STREAK:" + streakDays;
        }
        return mealDate.toString();
    }

    @Override
    public List<Map<String, Object>> listUserTasks(Long userId, int streakDays) {
        List<Task> tasks = taskMapper.selectList(new QueryWrapper<Task>()
                .eq("status", "ACTIVE")
                .orderByAsc("sort_no")
                .orderByAsc("id"));
        Map<Long, Long> totalCounts = new HashMap<>();
        for (Map<String, Object> row : userTaskMapper.countByTaskForUser(userId)) {
            totalCounts.put(toLong(row.get("taskId")), toLong(row.get("totalCount")));
        }
        Map<Long, Integer> todayCounts = new HashMap<>();
        String today = LocalDate.now().toString();
        for (Map<String, Object> row : userTaskMapper.countTodayByTaskForUser(userId, today)) {
            todayCounts.put(toLong(row.get("taskId")), toInt(row.get("todayCount")));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Task task : tasks) {
            Map<String, Object> item = toTaskMap(task);
            long total = totalCounts.getOrDefault(task.getId(), 0L);
            int todayCount = todayCounts.getOrDefault(task.getId(), 0);
            String repeatType = task.getRepeatType();
            boolean completedToday = "ONCE".equals(repeatType) ? total > 0 : todayCount > 0;
            item.put("completedToday", completedToday);
            item.put("todayCount", todayCount);
            item.put("totalCompleted", total);
            item.put("streakDays", streakDays);
            result.add(item);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> listAllTasks() {
        List<Task> tasks = taskMapper.selectList(new QueryWrapper<Task>()
                .orderByAsc("sort_no")
                .orderByAsc("id"));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Task task : tasks) {
            Map<String, Object> item = toTaskMap(task);
            item.put("completedToday", false);
            item.put("todayCount", 0);
            item.put("totalCompleted", 0L);
            result.add(item);
        }
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> createTask(Map<String, Object> data) {
        Task task = new Task();
        LocalDateTime now = LocalDateTime.now();
        applyTaskData(task, data);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        taskMapper.insert(task);
        return toTaskMap(task);
    }

    @Override
    @Transactional
    public Map<String, Object> updateTask(Long id, Map<String, Object> data) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw BusinessException.notFound("任务不存在");
        }
        applyTaskData(task, data);
        task.setUpdatedAt(LocalDateTime.now());
        taskMapper.updateById(task);
        return toTaskMap(task);
    }

    @Override
    @Transactional
    public void deleteTask(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw BusinessException.notFound("任务不存在");
        }
        taskMapper.deleteById(id);
    }

    private void applyTaskData(Task task, Map<String, Object> data) {
        String name = trimToNull(data.get("name"));
        if (name == null) {
            throw BusinessException.badRequest("任务名称不能为空");
        }
        if (name.length() > 64) {
            throw BusinessException.badRequest("任务名称不能超过 64 个字符");
        }
        String triggerType = trimToNull(data.get("triggerType"));
        if (triggerType == null || !TRIGGER_TYPES.contains(triggerType)) {
            throw BusinessException.badRequest("触发类型不正确");
        }
        String repeatType = trimToNull(data.get("repeatType"));
        if (repeatType == null || !REPEAT_TYPES.contains(repeatType)) {
            throw BusinessException.badRequest("重复方式不正确");
        }
        int reward = toInt(data.get("reward"));
        if (reward <= 0 || reward > 100000) {
            throw BusinessException.badRequest("奖励数量必须大于 0");
        }
        String mealType = trimToNull(data.get("mealType"));
        if (mealType != null && !MEAL_TYPES.contains(mealType)) {
            throw BusinessException.badRequest("用餐类型不正确");
        }
        if (!"RECORD_MEAL".equals(triggerType)) {
            mealType = "";
        } else if (mealType == null) {
            mealType = "";
        }
        int targetValue = toInt(data.get("targetValue"));
        if ("STREAK_DAYS".equals(triggerType)) {
            if (targetValue <= 0 || targetValue > 3650) {
                throw BusinessException.badRequest("目标数值必须大于 0");
            }
        } else {
            targetValue = 0;
        }
        String mealRule = "";
        if ("MEAL_COMBO".equals(triggerType)) {
            Map<String, String> rules = normalizeMealRules(data.get("mealRules"));
            boolean hasRequired = false;
            for (String value : rules.values()) {
                if ("REQUIRED".equals(value)) {
                    hasRequired = true;
                    break;
                }
            }
            if (!hasRequired) {
                throw BusinessException.badRequest("餐次组合至少需要一个必选餐次");
            }
            mealRule = serializeMealRules(rules);
        }
        String status = trimToNull(data.get("status"));
        if (status == null) {
            status = "ACTIVE";
        }
        if (!STATUSES.contains(status)) {
            throw BusinessException.badRequest("状态值不正确");
        }
        task.setName(name);
        task.setTriggerType(triggerType);
        task.setMealType(mealType);
        task.setMealRule(mealRule);
        task.setTargetValue(targetValue);
        task.setReward(reward);
        task.setRepeatType(repeatType);
        task.setStatus(status);
        task.setSortNo(toInt(data.get("sortNo")));
    }

    private Map<String, Object> toTaskMap(Task task) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", task.getId());
        item.put("name", task.getName());
        item.put("triggerType", task.getTriggerType());
        item.put("mealType", task.getMealType() == null ? "" : task.getMealType());
        Map<String, String> mealRules = "MEAL_COMBO".equals(task.getTriggerType())
                ? parseStoredMealRules(task.getMealRule())
                : new LinkedHashMap<>();
        item.put("mealRules", mealRules);
        item.put("targetValue", task.getTargetValue() == null ? 0 : task.getTargetValue());
        item.put("reward", task.getReward() == null ? 0 : task.getReward());
        item.put("repeatType", task.getRepeatType());
        item.put("status", task.getStatus());
        item.put("sortNo", task.getSortNo() == null ? 0 : task.getSortNo());
        item.put("createdAt", task.getCreatedAt() == null ? null : task.getCreatedAt().toString());
        item.put("updatedAt", task.getUpdatedAt() == null ? null : task.getUpdatedAt().toString());
        return item;
    }

    private Map<String, String> normalizeMealRules(Object raw) {
        Map<String, String> rules = new LinkedHashMap<>();
        for (String type : MEAL_TYPE_ORDER) {
            rules.put(type, "FORBIDDEN");
        }
        if (raw == null) {
            return rules;
        }
        if (!(raw instanceof Map<?, ?> input)) {
            throw BusinessException.badRequest("餐次规则格式不正确");
        }
        for (Map.Entry<?, ?> entry : input.entrySet()) {
            String type = entry.getKey() == null
                    ? "" : String.valueOf(entry.getKey()).trim().toUpperCase(Locale.ROOT);
            if (!MEAL_TYPES.contains(type)) {
                throw BusinessException.badRequest("用餐类型不正确");
            }
            String value = entry.getValue() == null
                    ? "" : String.valueOf(entry.getValue()).trim().toUpperCase(Locale.ROOT);
            if (value.isEmpty()) {
                rules.put(type, "FORBIDDEN");
                continue;
            }
            if (!MEAL_RULES.contains(value)) {
                throw BusinessException.badRequest("餐次规则不正确");
            }
            rules.put(type, value);
        }
        return rules;
    }

    private String serializeMealRules(Map<String, String> rules) {
        StringBuilder builder = new StringBuilder();
        for (String type : MEAL_TYPE_ORDER) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(type).append('=').append(rules.getOrDefault(type, "FORBIDDEN"));
        }
        return builder.toString();
    }

    private Map<String, String> parseStoredMealRules(String raw) {
        Map<String, String> rules = new LinkedHashMap<>();
        for (String type : MEAL_TYPE_ORDER) {
            rules.put(type, "FORBIDDEN");
        }
        if (raw == null || raw.isBlank()) {
            return rules;
        }
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int separator = trimmed.indexOf('=');
            if (separator < 0) {
                separator = trimmed.indexOf(':');
            }
            if (separator <= 0) {
                continue;
            }
            String type = trimmed.substring(0, separator).trim().toUpperCase(Locale.ROOT);
            String value = trimmed.substring(separator + 1).trim().toUpperCase(Locale.ROOT);
            if (MEAL_TYPES.contains(type) && MEAL_RULES.contains(value)) {
                rules.put(type, value);
            }
        }
        return rules;
    }

    private static String trimToNull(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private static int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private static long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
