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
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
            "RECORD_MEAL", "THREE_MEALS", "STREAK_DAYS", "MEAL_COMBO", "DAILY_PLAN");
    private static final Set<String> REPEAT_TYPES = Set.of("DAILY_REPEAT", "DAILY_ONCE", "ONCE", "REPEATABLE");
    private static final Set<String> STATUSES = Set.of("ACTIVE", "DISABLED");
    private static final Set<String> MEAL_TYPES = Set.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");
    private static final List<String> MEAL_TYPE_ORDER = List.of("BREAKFAST", "LUNCH", "DINNER", "SNACK");
    private static final Set<String> MEAL_RULES = Set.of("REQUIRED", "OPTIONAL", "FORBIDDEN");
    private static final Set<String> SETTLEMENT_MODES = Set.of("ON_SUBMIT", "DAILY_SETTLEMENT");
    private static final Set<String> BUDGET_OPERATORS = Set.of("GTE", "EQ", "LTE");
    private static final List<String> DAILY_PLAN_REPEAT_TYPES = List.of("DAILY_ONCE", "ONCE");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final TaskMapper taskMapper;
    private final UserTaskMapper userTaskMapper;
    private final TaskFactMapper taskFactMapper;
    private final PointsService pointsService;
    private final ObjectMapper objectMapper;

    public TaskServiceImpl(TaskMapper taskMapper, UserTaskMapper userTaskMapper,
                           TaskFactMapper taskFactMapper, PointsService pointsService,
                           ObjectMapper objectMapper) {
        this.taskMapper = taskMapper;
        this.userTaskMapper = userTaskMapper;
        this.taskFactMapper = taskFactMapper;
        this.pointsService = pointsService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public Map<String, Object> handleMealChange(Long userId, List<LocalDate> affectedDates,
                                                LocalDate mealDate, int streakDays) {
        return reconcileTasks(userId, loadActiveTasks(), affectedDates, mealDate,
                streakDays, false);
    }

    @Override
    @Transactional
    public void settleDailyTasks() {
        List<Task> tasks = loadActiveTasks().stream()
                .filter(task -> "DAILY_SETTLEMENT".equals(task.getSettlementMode()))
                .toList();
        if (tasks.isEmpty()) {
            return;
        }
        LocalDate today = LocalDate.now(ZONE);
        for (Long userId : taskFactMapper.selectUserIdsWithFactsBefore(today)) {
            reconcileTasks(userId, tasks, List.of(), null, 0, true);
        }
    }

    private List<Task> loadActiveTasks() {
        return taskMapper.selectList(new QueryWrapper<Task>()
                .eq("status", "ACTIVE")
                .orderByAsc("sort_no")
                .orderByAsc("id"));
    }

    private Map<String, Object> reconcileTasks(Long userId, List<Task> tasks,
                                               List<LocalDate> affectedDates,
                                               LocalDate mealDate, int streakDays,
                                               boolean settlementRun) {
        Map<LocalDate, DailyMealFacts> facts = loadMealFacts(userId);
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
        LocalDate today = LocalDate.now(ZONE);
        if (settlementRun) {
            for (LocalDate date : facts.keySet()) {
                if (date.isBefore(today)) {
                    dates.add(date);
                }
            }
        }
        LocalDateTime now = LocalDateTime.now(ZONE);
        int awardedPoints = 0;
        int revokedPoints = 0;
        List<String> completedTasks = new ArrayList<>();
        List<String> revokedTasks = new ArrayList<>();

        for (Task task : tasks) {
            if ("STREAK_DAYS".equals(task.getTriggerType())) {
                if (settlementRun || "DAILY_SETTLEMENT".equals(task.getSettlementMode())) {
                    continue;
                }
                int effectiveStreak = Boolean.FALSE.equals(task.getAllowBackfill())
                        ? currentStreakDays(facts, today, task) : streakDays;
                String periodKey = resolveStreakPeriodKey(task, mealDate, effectiveStreak, today);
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

            boolean dailySettlement = "DAILY_SETTLEMENT".equals(task.getSettlementMode());
            LocalDate settlementStart = dailySettlement ? task.getSettlementStartDate() : null;
            Set<LocalDate> evaluationDates = new LinkedHashSet<>(dates);
            if (dailySettlement) {
                evaluationDates.removeIf(date -> !date.isBefore(today)
                        || (settlementStart != null && date.isBefore(settlementStart)));
            }
            String repeatType = task.getRepeatType() == null ? "ONCE" : task.getRepeatType();
            boolean once = "ONCE".equals(repeatType);
            Set<String> validKeys = new LinkedHashSet<>();
            if (once) {
                if (dailySettlement) {
                    boolean hasEligibleDate = facts.keySet().stream()
                            .anyMatch(date -> date.isBefore(today)
                                    && (settlementStart == null || !date.isBefore(settlementStart)));
                    if (!hasEligibleDate) {
                        continue;
                    }
                }
                if (isOnceSatisfied(task, facts, dailySettlement ? settlementStart : null,
                        dailySettlement ? today : null)) {
                    validKeys.add("ONCE");
                }
            } else {
                if (dailySettlement && evaluationDates.isEmpty()) {
                    continue;
                }
                for (LocalDate date : evaluationDates) {
                    validKeys.addAll(validDateKeys(task, repeatType, date,
                            facts.getOrDefault(date, DailyMealFacts.EMPTY)));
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
                if (dailySettlement && settlementStart != null
                        && row.getCompletedAt() != null
                        && row.getCompletedAt().toLocalDate().isBefore(settlementStart)) {
                    continue;
                }
                String key = row.getPeriodKey();
                boolean relevant = once ? "ONCE".equals(key)
                        : isKeyForDates(key, dailySettlement ? evaluationDates : dates);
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

    private Map<LocalDate, DailyMealFacts> loadMealFacts(Long userId) {
        Map<LocalDate, DailyMealFacts> facts = new HashMap<>();
        for (Map<String, Object> row : taskFactMapper.selectMealFactsByUser(userId)) {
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
            BigDecimal cost = decimalValue(row.get("totalCost"));
            LocalDate recordedDate;
            try {
                recordedDate = row.get("recordedDate") == null
                        ? null : LocalDate.parse(String.valueOf(row.get("recordedDate")));
            } catch (Exception ignored) {
                recordedDate = null;
            }
            boolean backfilled = recordedDate != null && recordedDate.isAfter(date);
            facts.computeIfAbsent(date, key -> new DailyMealFacts())
                    .add(type, cost == null ? BigDecimal.ZERO : cost, backfilled);
        }
        return facts;
    }

    private boolean isOnceSatisfied(Task task, Map<LocalDate, DailyMealFacts> facts,
                                    LocalDate earliestInclusive, LocalDate beforeExclusive) {
        for (Map.Entry<LocalDate, DailyMealFacts> entry : facts.entrySet()) {
            LocalDate date = entry.getKey();
            if (earliestInclusive != null && date.isBefore(earliestInclusive)) {
                continue;
            }
            if (beforeExclusive != null && !date.isBefore(beforeExclusive)) {
                continue;
            }
            if (isSatisfiedForDate(task, entry.getValue())) {
                return true;
            }
        }
        return false;
    }

    private boolean isSatisfiedForDate(Task task, DailyMealFacts facts) {
        String triggerType = task.getTriggerType();
        if (triggerType == null || facts == null || facts.types.isEmpty()) {
            return false;
        }
        Set<String> types = eligibleTypes(task, facts);
        if (types.isEmpty()) {
            return false;
        }
        return switch (triggerType) {
            case "RECORD_MEAL" -> {
                String requiredMealType = task.getMealType();
                yield requiredMealType == null || requiredMealType.isBlank()
                        || types.contains(requiredMealType);
            }
            case "THREE_MEALS" -> hasThreeMeals(types);
            case "MEAL_COMBO" -> isComboSatisfied(
                    types, parseStoredMealRules(task.getMealRule()));
            case "DAILY_PLAN" -> DailyPlanRuleEvaluator.isSatisfied(
                    types, eligibleCost(task, facts),
                    parseStoredMealRules(task.getMealRule()), parseRuleConfig(task.getRuleConfig()));
            default -> false;
        };
    }

    private Set<String> validDateKeys(Task task, String repeatType, LocalDate date,
                                      DailyMealFacts facts) {
        Set<String> keys = new LinkedHashSet<>();
        Set<String> recordedTypes = facts == null ? Set.of() : eligibleTypes(task, facts);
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
            case "DAILY_PLAN" -> {
                if (isSatisfiedForDate(task, facts)) {
                    keys.add(dateKey);
                }
            }
            default -> {
            }
        }
        return keys;
    }

    private static Set<String> eligibleTypes(Task task, DailyMealFacts facts) {
        return Boolean.FALSE.equals(task.getAllowBackfill())
                ? facts.onTimeTypes : facts.types;
    }

    private static BigDecimal eligibleCost(Task task, DailyMealFacts facts) {
        return Boolean.FALSE.equals(task.getAllowBackfill())
                ? facts.onTimeCost : facts.totalCost;
    }

    private static int currentStreakDays(Map<LocalDate, DailyMealFacts> facts, LocalDate today,
                                         Task task) {
        int streak = 0;
        LocalDate cursor = today;
        while (true) {
            DailyMealFacts dayFacts = facts.get(cursor);
            if (dayFacts == null || eligibleTypes(task, dayFacts).isEmpty()) {
                return streak;
            }
            streak++;
            cursor = cursor.minusDays(1);
        }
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
        List<Task> tasks = loadActiveTasks();
        Map<LocalDate, DailyMealFacts> facts = loadMealFacts(userId);
        Map<Long, Long> totalCounts = new HashMap<>();
        for (Map<String, Object> row : userTaskMapper.countByTaskForUser(userId)) {
            totalCounts.put(toLong(row.get("taskId")), toLong(row.get("totalCount")));
        }
        Map<Long, Integer> todayCounts = new HashMap<>();
        LocalDate todayDate = LocalDate.now(ZONE);
        String today = todayDate.toString();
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
            boolean pendingSettlement = "DAILY_SETTLEMENT".equals(task.getSettlementMode())
                    && !completedToday
                    && !facts.getOrDefault(todayDate, DailyMealFacts.EMPTY).types.isEmpty();
            item.put("completedToday", completedToday);
            item.put("pendingSettlement", pendingSettlement);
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
            item.put("pendingSettlement", false);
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
        LocalDateTime now = LocalDateTime.now(ZONE);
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
        task.setUpdatedAt(LocalDateTime.now(ZONE));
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
        if ("DAILY_PLAN".equals(triggerType)
                && !DAILY_PLAN_REPEAT_TYPES.contains(repeatType)) {
            throw BusinessException.badRequest("每日预算任务只能选择每天一次或只完成一次");
        }
        String existingMode = task.getId() == null ? null : task.getSettlementMode();
        String settlementMode = trimToNull(data.get("settlementMode"));
        if (settlementMode == null) {
            settlementMode = existingMode != null ? existingMode
                    : ("DAILY_PLAN".equals(triggerType)
                    ? "DAILY_SETTLEMENT" : "ON_SUBMIT");
        }
        if (!SETTLEMENT_MODES.contains(settlementMode)) {
            throw BusinessException.badRequest("结算方式不正确");
        }
        if ("STREAK_DAYS".equals(triggerType)
                && "DAILY_SETTLEMENT".equals(settlementMode)) {
            throw BusinessException.badRequest("连续记录任务仅支持提交制");
        }
        String mealRule = "";
        if ("MEAL_COMBO".equals(triggerType) || "DAILY_PLAN".equals(triggerType)) {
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
        String ruleConfig = "";
        if ("DAILY_PLAN".equals(triggerType)) {
            ruleConfig = serializeRuleConfig(normalizeDailyPlanConfig(data.get("ruleConfig")));
        }
        boolean allowBackfill = toBoolean(data.get("allowBackfill"),
                task.getAllowBackfill() == null || task.getAllowBackfill());
        String status = trimToNull(data.get("status"));
        if (status == null) {
            status = "ACTIVE";
        }
        if (!STATUSES.contains(status)) {
            throw BusinessException.badRequest("状态值不正确");
        }
        LocalDate settlementStartDate = task.getSettlementStartDate();
        if ("DAILY_SETTLEMENT".equals(settlementMode)) {
            if (!"DAILY_SETTLEMENT".equals(existingMode) || settlementStartDate == null) {
                settlementStartDate = LocalDate.now(ZONE);
            }
        } else {
            settlementStartDate = null;
        }
        task.setName(name);
        task.setTriggerType(triggerType);
        task.setMealType(mealType);
        task.setMealRule(mealRule);
        task.setRuleConfig(ruleConfig);
        task.setSettlementMode(settlementMode);
        task.setSettlementStartDate(settlementStartDate);
        task.setAllowBackfill(allowBackfill);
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
                || "DAILY_PLAN".equals(task.getTriggerType())
                ? parseStoredMealRules(task.getMealRule())
                : new LinkedHashMap<>();
        item.put("mealRules", mealRules);
        item.put("ruleConfig", parseRuleConfig(task.getRuleConfig()));
        item.put("settlementMode", task.getSettlementMode() == null
                ? "ON_SUBMIT" : task.getSettlementMode());
        item.put("allowBackfill", task.getAllowBackfill() == null
                || task.getAllowBackfill());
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

    private Map<String, Object> normalizeDailyPlanConfig(Object raw) {
        if (!(raw instanceof Map<?, ?> input)) {
            throw BusinessException.badRequest("每日预算规则不能为空");
        }
        BigDecimal dailyLimit = moneyValue(input.get("dailyLimit"));
        if (dailyLimit == null || dailyLimit.signum() <= 0) {
            throw BusinessException.badRequest("每日预算必须大于 0");
        }
        BigDecimal remainingAmount = moneyValue(input.get("remainingAmount"));
        if (remainingAmount == null || remainingAmount.signum() < 0) {
            throw BusinessException.badRequest("剩余金额不能小于 0");
        }
        String operator = trimToNull(input.get("remainingOperator"));
        operator = operator == null ? "" : operator.toUpperCase(Locale.ROOT);
        if (!BUDGET_OPERATORS.contains(operator)) {
            throw BusinessException.badRequest("剩余金额条件不正确");
        }
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("dailyLimit", dailyLimit);
        config.put("remainingOperator", operator);
        config.put("remainingAmount", remainingAmount);
        return config;
    }

    private String serializeRuleConfig(Map<String, Object> config) {
        try {
            return objectMapper.writeValueAsString(config);
        } catch (Exception exception) {
            throw BusinessException.badRequest("规则配置格式不正确");
        }
    }

    private Map<String, Object> parseRuleConfig(String raw) {
        Map<String, Object> config = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return config;
        }
        try {
            Object parsed = objectMapper.readValue(raw, Map.class);
            if (parsed instanceof Map<?, ?> map) {
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (entry.getKey() != null) {
                        config.put(String.valueOf(entry.getKey()), entry.getValue());
                    }
                }
            }
        } catch (Exception ignored) {
            return new LinkedHashMap<>();
        }
        return config;
    }

    private static BigDecimal moneyValue(Object value) {
        BigDecimal decimal = decimalValue(value);
        if (decimal == null || decimal.abs().compareTo(new BigDecimal("100000000")) >= 0) {
            return null;
        }
        return decimal.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal decimalValue(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return new BigDecimal(text.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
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

    private static boolean toBoolean(Object value, boolean defaultValue) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        if (value instanceof String text && !text.isBlank()) {
            return Boolean.parseBoolean(text.trim());
        }
        return defaultValue;
    }

    private static long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static final class DailyMealFacts {

        private static final DailyMealFacts EMPTY = new DailyMealFacts();

        private final Set<String> types = new HashSet<>();
        private final Set<String> onTimeTypes = new HashSet<>();
        private BigDecimal totalCost = BigDecimal.ZERO;
        private BigDecimal onTimeCost = BigDecimal.ZERO;

        private void add(String type, BigDecimal cost, boolean backfilled) {
            types.add(type);
            totalCost = totalCost.add(cost);
            if (!backfilled) {
                onTimeTypes.add(type);
                onTimeCost = onTimeCost.add(cost);
            }
        }
    }
}
