package com.fengplus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.system.config.FengPlusProperties;
import com.fengplus.system.service.AuthService;
import com.fengplus.system.entity.User;
import com.fengplus.system.mapper.DashboardMapper;
import com.fengplus.system.mapper.UserDataMapper;
import com.fengplus.system.mapper.UserMapper;
import com.fengplus.system.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final UserDataMapper userDataMapper;
    private final DashboardMapper dashboardMapper;
    private final FengPlusProperties properties;
    private final AuthService authService;

    public UserServiceImpl(UserMapper userMapper, UserDataMapper userDataMapper,
                           DashboardMapper dashboardMapper, FengPlusProperties properties,
                           AuthService authService) {
        this.userMapper = userMapper;
        this.userDataMapper = userDataMapper;
        this.dashboardMapper = dashboardMapper;
        this.properties = properties;
        this.authService = authService;
    }

    @Override
    @Transactional
    public Map<String, Object> loginOrCreateUser(String sub, String username, String nickname,
                                                String avatarUrl, String email) {
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("shyid_sub", sub));
        LocalDateTime now = LocalDateTime.now();
        String initAdmin = properties.initAdminUsername();
        if (user == null) {
            user = new User();
            user.setShyidSub(sub);
            user.setUsername(username);
            user.setNickname(nickname);
            user.setAvatarUrl(avatarUrl);
            user.setEmail(email);
            user.setIsAdmin(matchesAdmin(username, initAdmin) ? 1 : 0);
            user.setStatus("ACTIVE");
            user.setStreakDays(0);
            user.setCreatedAt(now);
            user.setUpdatedAt(now);
            userMapper.insert(user);
        } else {
            if ("DISABLED".equals(user.getStatus())) {
                throw BusinessException.forbidden("账号已被禁用");
            }
            user.setUsername(username);
            user.setNickname(nickname);
            user.setAvatarUrl(avatarUrl);
            user.setEmail(email);
            user.setUpdatedAt(now);
            userMapper.updateById(user);
        }
        return toAuthUser(user);
    }

    @Override
    public Map<String, Object> findAuthUser(Long userId) {
        User user = userMapper.selectById(userId);
        return user == null ? null : toAuthUser(user);
    }

    @Override
    public Map<String, Object> listUsers(String keyword, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = keyword == null ? "" : keyword.trim();
        int offset = (safePage - 1) * safeSize;
        List<Map<String, Object>> rows = userMapper.selectAdminUsers(kw, offset, safeSize);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", toLong(row.get("id")));
            item.put("username", row.get("username"));
            item.put("nickname", row.get("nickname"));
            item.put("avatarUrl", row.get("avatarUrl"));
            item.put("email", row.get("email"));
            item.put("isAdmin", toBool(row.get("isAdmin")));
            item.put("status", row.get("status"));
            item.put("streakDays", toInt(row.get("streakDays")));
            item.put("balance", toInt(row.get("balance")));
            item.put("createdAt", row.get("createdAt"));
            items.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("total", userMapper.countAdminUsers(kw));
        result.put("page", safePage);
        result.put("size", safeSize);
        return result;
    }

    @Override
    @Transactional
    public void updateStatus(Long operatorId, Long userId, String status) {
        if (!"ACTIVE".equals(status) && !"DISABLED".equals(status)) {
            throw BusinessException.badRequest("状态值不正确");
        }
        User user = requireUser(userId);
        if ("DISABLED".equals(status) && user.getId().equals(operatorId)) {
            throw BusinessException.badRequest("不能禁用当前登录账号");
        }
        user.setStatus(status);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public void updateAdmin(Long operatorId, Long userId, boolean admin) {
        if (operatorId != null && operatorId.equals(userId)) {
            throw BusinessException.badRequest("不能修改自己的管理员身份");
        }
        User user = requireUser(userId);
        if (!admin && Integer.valueOf(1).equals(user.getIsAdmin())) {
            Long otherAdmins = userMapper.selectCount(new QueryWrapper<User>()
                    .eq("is_admin", 1)
                    .ne("id", userId));
            if (otherAdmins == null || otherAdmins == 0) {
                throw BusinessException.conflict("至少保留一名管理员");
            }
        }
        user.setIsAdmin(admin ? 1 : 0);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public void deleteUser(Long operatorId, Long userId) {
        User user = requireUser(userId);
        if (user.getId().equals(operatorId)) {
            throw BusinessException.badRequest("不能删除当前登录账号");
        }
        if (Integer.valueOf(1).equals(user.getIsAdmin())) {
            Long otherAdmins = userMapper.selectCount(new QueryWrapper<User>()
                    .eq("is_admin", 1)
                    .ne("id", userId));
            if (otherAdmins == null || otherAdmins == 0) {
                throw BusinessException.conflict("至少保留一名管理员");
            }
        }
        userDataMapper.deleteMealImagesByUser(userId);
        userDataMapper.deleteMealItemsByUser(userId);
        userDataMapper.deleteMealsByUser(userId);
        userDataMapper.deleteUserTasksByUser(userId);
        userDataMapper.deletePointsLogsByUser(userId);
        userDataMapper.deletePointsAccountByUser(userId);
        userDataMapper.deleteExchangeOrdersByUser(userId);
        userDataMapper.deleteAiUsageByUser(userId);
        userDataMapper.deleteFilesByUser(userId);
        userMapper.deleteById(userId);
        authService.clearUserSessions(userId);
    }

    @Override
    @Transactional
    public Map<String, Object> recalculateStreak(Long userId) {
        User user = requireUser(userId);
        LocalDate lastRecordDate = dashboardMapper.selectLastRecordDate(userId);
        int current = user.getStreakDays() == null ? 0 : user.getStreakDays();
        if (!LocalDate.now().equals(lastRecordDate)) {
            current = 0;
        } else {
            current = dashboardMapper.selectStreakDays(userId);
        }
        boolean changed = current != current(user.getStreakDays())
                || !Objects.equals(lastRecordDate, user.getLastRecordDate());
        if (changed) {
            user.setStreakDays(current);
            user.setLastRecordDate(lastRecordDate);
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.updateById(user);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("streakDays", current);
        result.put("increased", current > current(user.getStreakDays()));
        return result;
    }

    private static int current(Integer value) {
        return value == null ? 0 : value;
    }

    @Override
    public Map<String, Object> getDashboard() {
        Map<String, Object> row = dashboardMapper.selectDashboard();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userCount", toLong(row.get("userCount")));
        result.put("mealCount", toLong(row.get("mealCount")));
        result.put("todayMealCount", toLong(row.get("todayMealCount")));
        result.put("todayCalorie", toLong(row.get("todayCalorie")));
        Object cost = row.get("todayCost");
        result.put("todayCost", cost instanceof BigDecimal b
                ? b.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        return result;
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return user;
    }

    private Map<String, Object> toAuthUser(User user) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("avatarUrl", user.getAvatarUrl());
        result.put("email", user.getEmail());
        result.put("isAdmin", Integer.valueOf(1).equals(user.getIsAdmin()));
        result.put("status", user.getStatus());
        result.put("streakDays", user.getStreakDays() == null ? 0 : user.getStreakDays());
        return result;
    }

    private static boolean matchesAdmin(String username, String initAdmin) {
        return initAdmin != null && !initAdmin.isBlank()
                && username != null && initAdmin.trim().equalsIgnoreCase(username.trim());
    }

    private static long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static boolean toBool(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() == 1;
        }
        if (value instanceof String text) {
            return "1".equals(text.trim()) || "true".equalsIgnoreCase(text.trim());
        }
        return false;
    }
}
