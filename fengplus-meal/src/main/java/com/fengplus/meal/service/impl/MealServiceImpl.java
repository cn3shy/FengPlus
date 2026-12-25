package com.fengplus.meal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.meal.entity.Meal;
import com.fengplus.meal.entity.MealImage;
import com.fengplus.meal.entity.MealItem;
import com.fengplus.meal.mapper.MealImageMapper;
import com.fengplus.meal.mapper.MealItemMapper;
import com.fengplus.meal.mapper.MealMapper;
import com.fengplus.meal.service.AiEstimateService;
import com.fengplus.meal.service.MealService;
import com.fengplus.meal.service.support.MealTypeResolver;
import com.fengplus.system.service.FileService;
import com.fengplus.system.service.UserService;
import com.fengplus.task.service.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class MealServiceImpl implements MealService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Map<String, Integer> MEAL_ORDER = Map.of(
            "BREAKFAST", 0, "LUNCH", 1, "DINNER", 2, "SNACK", 3);
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final MealMapper mealMapper;
    private final MealItemMapper mealItemMapper;
    private final MealImageMapper mealImageMapper;
    private final FileService fileService;
    private final UserService userService;
    private final TaskService taskService;
    private final AiEstimateService aiEstimateService;

    public MealServiceImpl(MealMapper mealMapper, MealItemMapper mealItemMapper,
                           MealImageMapper mealImageMapper, FileService fileService,
                           UserService userService, TaskService taskService,
                           AiEstimateService aiEstimateService) {
        this.mealMapper = mealMapper;
        this.mealItemMapper = mealItemMapper;
        this.mealImageMapper = mealImageMapper;
        this.fileService = fileService;
        this.userService = userService;
        this.taskService = taskService;
        this.aiEstimateService = aiEstimateService;
    }

    @Override
    public Map<String, Object> getDay(Long userId, LocalDate date) {
        LocalDate targetDate = date == null ? LocalDate.now(BUSINESS_ZONE) : date;
        List<Meal> meals = mealMapper.selectList(new QueryWrapper<Meal>()
                .eq("user_id", userId)
                .eq("meal_date", targetDate)
                .orderByAsc("id"));
        meals.sort(Comparator
                .comparingInt((Meal meal) -> MEAL_ORDER.getOrDefault(meal.getMealType(), 9))
                .thenComparing(Meal::getMealTime, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Meal::getId));

        List<Long> mealIds = new ArrayList<>();
        for (Meal meal : meals) {
            mealIds.add(meal.getId());
        }
        Map<Long, List<MealItem>> itemsByMeal = new HashMap<>();
        Map<Long, List<MealImage>> imagesByMeal = new HashMap<>();
        if (!mealIds.isEmpty()) {
            List<MealItem> items = mealItemMapper.selectList(
                    new QueryWrapper<MealItem>().in("meal_id", mealIds).orderByAsc("id"));
            for (MealItem item : items) {
                itemsByMeal.computeIfAbsent(item.getMealId(), key -> new ArrayList<>()).add(item);
            }
            List<MealImage> images = mealImageMapper.selectList(
                    new QueryWrapper<MealImage>().in("meal_id", mealIds).orderByAsc("id"));
            for (MealImage image : images) {
                imagesByMeal.computeIfAbsent(image.getMealId(), key -> new ArrayList<>()).add(image);
            }
        }

        int totalCalorie = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        List<Map<String, Object>> mealViews = new ArrayList<>();
        for (Meal meal : meals) {
            int mealCalorie = meal.getTotalCalorie() == null ? 0 : meal.getTotalCalorie();
            BigDecimal mealCost = money(meal.getTotalCost());
            totalCalorie += mealCalorie;
            totalCost = totalCost.add(mealCost);

            Map<String, Object> view = new LinkedHashMap<>();
            view.put("id", meal.getId());
            view.put("mealType", meal.getMealType());
            view.put("mealDate", meal.getMealDate() == null ? null : meal.getMealDate().toString());
            view.put("mealTime", meal.getMealTime() == null
                    ? null : meal.getMealTime().format(DATE_TIME_FORMAT));
            view.put("isBackfill", Boolean.TRUE.equals(meal.getIsBackfill()));
            view.put("totalCalorie", mealCalorie);
            view.put("totalCost", mealCost);
            view.put("remark", meal.getRemark() == null ? "" : meal.getRemark());

            List<Map<String, Object>> itemViews = new ArrayList<>();
            for (MealItem item : itemsByMeal.getOrDefault(meal.getId(), List.of())) {
                Map<String, Object> itemView = new LinkedHashMap<>();
                itemView.put("name", item.getName());
                itemView.put("portion", item.getPortion());
                itemView.put("calorie", item.getCalorie() == null ? 0 : item.getCalorie());
                itemView.put("price", money(item.getPrice()));
                itemViews.add(itemView);
            }
            view.put("items", itemViews);

            List<Map<String, Object>> imageViews = new ArrayList<>();
            for (MealImage image : imagesByMeal.getOrDefault(meal.getId(), List.of())) {
                Map<String, Object> imageView = new LinkedHashMap<>();
                imageView.put("fileId", image.getFileId());
                imageView.put("url", "/api/files/" + image.getFileId());
                imageViews.add(imageView);
            }
            view.put("images", imageViews);
            mealViews.add(view);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", targetDate.toString());
        result.put("totalCalorie", totalCalorie);
        result.put("totalCost", totalCost.setScale(2, RoundingMode.HALF_UP));
        result.put("mealCount", mealViews.size());
        result.put("meals", mealViews);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> create(Long userId, Map<String, Object> data) {
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        MealInput input = parseInput(userId, data, null, today);
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        boolean backfill = input.mealDate().isBefore(today);

        Meal meal = new Meal();
        meal.setUserId(userId);
        meal.setMealDate(input.mealDate());
        meal.setMealType(MealTypeResolver.resolve(input.mealTime().toLocalTime()));
        meal.setMealTime(input.mealTime());
        meal.setIsBackfill(backfill);
        meal.setTotalCalorie(input.totalCalorie());
        meal.setTotalCost(input.totalCost());
        meal.setRemark(input.remark());
        meal.setCreatedAt(now);
        meal.setUpdatedAt(now);
        mealMapper.insert(meal);

        saveChildren(meal.getId(), input);
        Map<String, Object> result = afterMealSaved(
                userId, meal.getId(), input, List.of(input.mealDate()));
        result.put("mealType", meal.getMealType());
        result.put("isBackfill", backfill);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> update(Long userId, Long mealId, Map<String, Object> data) {
        Meal meal = mealMapper.selectById(mealId);
        if (meal == null || !meal.getUserId().equals(userId)) {
            throw BusinessException.notFound("用餐记录不存在");
        }
        LocalDate oldMealDate = meal.getMealDate();
        if (data.get("mealDate") == null) {
            data = new LinkedHashMap<>(data);
            data.put("mealDate", oldMealDate);
        }
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        MealInput input = parseInput(userId, data, oldMealDate, today);
        boolean sameMealClock = meal.getMealTime() != null
                && Objects.equals(meal.getMealTime().toLocalTime(), input.mealTime().toLocalTime());
        String mealType = sameMealClock
                ? meal.getMealType()
                : MealTypeResolver.resolve(input.mealTime().toLocalTime());
        boolean backfill = Boolean.TRUE.equals(meal.getIsBackfill())
                || input.mealDate().isBefore(today);

        meal.setMealDate(input.mealDate());
        meal.setMealType(mealType);
        meal.setMealTime(input.mealTime());
        meal.setIsBackfill(backfill);
        meal.setTotalCalorie(input.totalCalorie());
        meal.setTotalCost(input.totalCost());
        meal.setRemark(input.remark());
        meal.setUpdatedAt(LocalDateTime.now());
        mealMapper.updateById(meal);

        mealItemMapper.delete(new QueryWrapper<MealItem>().eq("meal_id", mealId));
        mealImageMapper.delete(new QueryWrapper<MealImage>().eq("meal_id", mealId));
        saveChildren(mealId, input);
        Map<String, Object> result = afterMealSaved(
                userId, mealId, input, List.of(oldMealDate, input.mealDate()));
        result.put("mealType", mealType);
        result.put("isBackfill", backfill);
        return result;
    }

    @Override
    @Transactional
    public void delete(Long userId, Long mealId) {
        Meal meal = mealMapper.selectById(mealId);
        if (meal == null || !meal.getUserId().equals(userId)) {
            throw BusinessException.notFound("用餐记录不存在");
        }
        mealItemMapper.delete(new QueryWrapper<MealItem>().eq("meal_id", mealId));
        mealImageMapper.delete(new QueryWrapper<MealImage>().eq("meal_id", mealId));
        mealMapper.deleteById(mealId);
        Map<String, Object> streakResult = userService.recalculateStreak(userId);
        int streakDays = streakResult.get("streakDays") instanceof Number number
                ? number.intValue() : 0;
        taskService.handleMealChange(userId, List.of(meal.getMealDate()), meal.getMealDate(), streakDays);
    }

    @Override
    public Map<String, Object> estimate(Long userId, List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            throw BusinessException.badRequest("请先上传图片");
        }
        List<Map<String, Object>> fileDataList = new ArrayList<>();
        for (Long fileId : fileIds) {
            if (fileId == null) {
                throw BusinessException.badRequest("图片编号不正确");
            }
            fileDataList.add(fileService.getOwnedFileForAi(userId, fileId));
        }
        Map<String, Object> result = aiEstimateService.estimate(userId, fileDataList);
        Long primaryFileId = fileIds.get(0);
        result.put("fileId", primaryFileId);
        result.put("fileUrl", "/api/files/" + primaryFileId);
        return result;
    }

    private void saveChildren(Long mealId, MealInput input) {
        for (ItemInput item : input.items()) {
            MealItem entity = new MealItem();
            entity.setMealId(mealId);
            entity.setName(item.name());
            entity.setPortion(item.portion());
            entity.setCalorie(item.calorie());
            entity.setPrice(item.price());
            mealItemMapper.insert(entity);
        }
        for (Long fileId : input.imageIds()) {
            MealImage image = new MealImage();
            image.setMealId(mealId);
            image.setFileId(fileId);
            mealImageMapper.insert(image);
        }
    }

    private Map<String, Object> afterMealSaved(Long userId, Long mealId, MealInput input,
                                               List<LocalDate> affectedDates) {
        Map<String, Object> streakResult = userService.recalculateStreak(userId);
        int streakDays = streakResult.get("streakDays") instanceof Number number
                ? number.intValue() : 0;
        Map<String, Object> taskResult = taskService.handleMealChange(
                userId, affectedDates, input.mealDate(), streakDays);
        int awardedPoints = taskResult.get("awardedPoints") instanceof Number number
                ? number.intValue() : 0;
        int revokedPoints = taskResult.get("revokedPoints") instanceof Number number
                ? number.intValue() : 0;
        List<String> completedTasks = new ArrayList<>();
        if (taskResult.get("completedTasks") instanceof List<?> list) {
            for (Object value : list) {
                completedTasks.add(String.valueOf(value));
            }
        }
        List<String> revokedTasks = new ArrayList<>();
        if (taskResult.get("revokedTasks") instanceof List<?> list) {
            for (Object value : list) {
                revokedTasks.add(String.valueOf(value));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", mealId);
        result.put("totalCalorie", input.totalCalorie());
        result.put("totalCost", input.totalCost());
        result.put("pointsEarned", awardedPoints - revokedPoints);
        result.put("revokedPoints", revokedPoints);
        result.put("completedTasks", completedTasks);
        result.put("revokedTasks", revokedTasks);
        return result;
    }

    private MealInput parseInput(Long userId, Map<String, Object> data, LocalDate fallbackDate,
                                 LocalDate today) {
        LocalDate mealDate = parseDate(data.get("mealDate"));
        if (mealDate == null) {
            mealDate = fallbackDate;
        }
        if (mealDate == null) {
            throw BusinessException.badRequest("用餐日期不能为空");
        }
        if (mealDate.isAfter(today)) {
            throw BusinessException.badRequest("不能记录未来日期的用餐");
        }
        String remark = data.get("remark") == null ? "" : String.valueOf(data.get("remark")).trim();
        if (remark.length() > 255) {
            throw BusinessException.badRequest("备注不能超过 255 个字符");
        }
        LocalDateTime mealTime = parseDateTime(data.get("mealTime"));
        if (mealTime == null) {
            mealTime = mealDate.equals(today)
                    ? LocalDateTime.of(mealDate, LocalTime.now(BUSINESS_ZONE).withNano(0))
                    : mealDate.atTime(12, 0);
        } else {
            mealTime = LocalDateTime.of(mealDate, mealTime.toLocalTime().withNano(0));
        }

        if (!(data.get("items") instanceof List<?> rawItems) || rawItems.isEmpty()) {
            throw BusinessException.badRequest("请至少添加一道菜品");
        }
        if (rawItems.size() > 50) {
            throw BusinessException.badRequest("菜品数量过多");
        }
        List<ItemInput> items = new ArrayList<>();
        int totalCalorie = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        for (Object raw : rawItems) {
            if (!(raw instanceof Map<?, ?> map)) {
                throw BusinessException.badRequest("菜品数据不正确");
            }
            String name = map.get("name") == null ? "" : String.valueOf(map.get("name")).trim();
            if (name.isEmpty()) {
                throw BusinessException.badRequest("菜品名称不能为空");
            }
            if (name.length() > 64) {
                throw BusinessException.badRequest("菜品名称不能超过 64 个字符");
            }
            String portion = map.get("portion") == null ? "" : String.valueOf(map.get("portion")).trim();
            if (portion.isEmpty()) {
                portion = "1份";
            }
            if (portion.length() > 64) {
                throw BusinessException.badRequest("分量描述过长");
            }
            int calorie = parseNonNegativeInt(map.get("calorie"), "热量");
            BigDecimal price = parseNonNegativeMoney(map.get("price"), "价格");
            items.add(new ItemInput(name, portion, calorie, price));
            totalCalorie += calorie;
            totalCost = totalCost.add(price);
        }

        LinkedHashSet<Long> imageIdSet = new LinkedHashSet<>();
        if (data.get("imageIds") instanceof List<?> rawIds) {
            for (Object raw : rawIds) {
                if (raw == null) {
                    continue;
                }
                long id;
                if (raw instanceof Number number) {
                    id = number.longValue();
                } else {
                    try {
                        id = Long.parseLong(String.valueOf(raw).trim());
                    } catch (NumberFormatException exception) {
                        throw BusinessException.badRequest("图片编号不正确");
                    }
                }
                imageIdSet.add(id);
            }
        }
        List<Long> imageIds = new ArrayList<>(imageIdSet);
        if (!imageIds.isEmpty()) {
            fileService.requireOwnedFiles(userId, imageIds);
        }
        return new MealInput(mealDate, mealTime, remark, items,
                totalCalorie, totalCost.setScale(2, RoundingMode.HALF_UP), imageIds);
    }

    private static LocalDate parseDate(Object value) {
        if (value instanceof LocalDate date) {
            return date;
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return LocalDate.parse(text.trim());
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
        return null;
    }

    private static LocalDateTime parseDateTime(Object value) {
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof String text && !text.isBlank()) {
            String normalized = text.trim().replace(' ', 'T');
            try {
                return LocalDateTime.parse(normalized, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
        return null;
    }

    private static int parseNonNegativeInt(Object value, String label) {
        int result;
        if (value == null) {
            result = 0;
        } else if (value instanceof Number number) {
            result = number.intValue();
        } else {
            try {
                result = new BigDecimal(String.valueOf(value).trim()).intValue();
            } catch (Exception exception) {
                throw BusinessException.badRequest(label + "格式不正确");
            }
        }
        if (result < 0) {
            throw BusinessException.badRequest(label + "不能为负数");
        }
        return result;
    }

    private static BigDecimal parseNonNegativeMoney(Object value, String label) {
        BigDecimal result;
        if (value == null || String.valueOf(value).isBlank()) {
            result = BigDecimal.ZERO;
        } else {
            try {
                result = new BigDecimal(String.valueOf(value).trim());
            } catch (Exception exception) {
                throw BusinessException.badRequest(label + "格式不正确");
            }
        }
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw BusinessException.badRequest(label + "不能为负数");
        }
        return result.setScale(2, RoundingMode.HALF_UP);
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

    private record ItemInput(String name, String portion, int calorie, BigDecimal price) {
    }

    private record MealInput(LocalDate mealDate, LocalDateTime mealTime, String remark,
                             List<ItemInput> items, int totalCalorie,
                             BigDecimal totalCost, List<Long> imageIds) {
    }
}
