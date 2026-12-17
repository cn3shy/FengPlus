package com.fengplus.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.system.service.UserService;
import com.fengplus.task.entity.PointsAccount;
import com.fengplus.task.entity.PointsLog;
import com.fengplus.task.mapper.PointsAccountMapper;
import com.fengplus.task.mapper.PointsLogMapper;
import com.fengplus.task.service.PointsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PointsServiceImpl implements PointsService {

    private static final Set<String> BIZ_TYPES = Set.of(
            "TASK", "TASK_REVOKE", "EXCHANGE", "EXCHANGE_REFUND", "GACHA", "ADMIN_ADJUST");

    private final PointsAccountMapper accountMapper;
    private final PointsLogMapper logMapper;
    private final UserService userService;

    public PointsServiceImpl(PointsAccountMapper accountMapper, PointsLogMapper logMapper,
                             UserService userService) {
        this.accountMapper = accountMapper;
        this.logMapper = logMapper;
        this.userService = userService;
    }

    @Override
    public Map<String, Object> getBalance(Long userId) {
        PointsAccount account = accountMapper.selectById(userId);
        int balance = account == null || account.getBalance() == null ? 0 : account.getBalance();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("balance", balance);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> getBalanceForUpdate(Long userId) {
        PointsAccount account = accountMapper.selectForUpdate(userId);
        int balance = account == null || account.getBalance() == null ? 0 : account.getBalance();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("balance", balance);
        return result;
    }

    @Override
    public Map<String, Object> listLogs(Long userId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<Map<String, Object>> rows = logMapper.selectLogsPage(userId, offset, safeSize);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", toLong(row.get("id")));
            item.put("changeValue", toInt(row.get("changeValue")));
            item.put("balanceAfter", toInt(row.get("balanceAfter")));
            item.put("bizType", row.get("bizType"));
            item.put("bizId", row.get("bizId") == null ? null : toLong(row.get("bizId")));
            item.put("remark", row.get("remark"));
            item.put("createdAt", row.get("createdAt"));
            items.add(item);
        }
        Long total = logMapper.selectCount(new QueryWrapper<PointsLog>().eq("user_id", userId));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("total", total == null ? 0L : total);
        result.put("page", safePage);
        result.put("size", safeSize);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> adjust(Long userId, int changeValue, String remark) {
        if (userService.findAuthUser(userId) == null) {
            throw BusinessException.notFound("用户不存在");
        }
        String note = remark == null || remark.isBlank() ? "管理员调整" : remark.trim();
        if (note.length() > 128) {
            note = note.substring(0, 128);
        }
        return change(userId, changeValue, "ADMIN_ADJUST", null, note);
    }

    @Override
    @Transactional
    public Map<String, Object> change(Long userId, int changeValue, String bizType,
                                      Long bizId, String remark) {
        if (changeValue == 0) {
            throw BusinessException.badRequest("变动数量不能为 0");
        }
        if (!BIZ_TYPES.contains(bizType)) {
            throw new IllegalArgumentException("Unsupported points biz type: " + bizType);
        }
        accountMapper.insertIgnore(userId);
        PointsAccount account = accountMapper.selectForUpdate(userId);
        if (account == null) {
            throw new IllegalStateException("Points account missing for user " + userId);
        }
        int balance = account.getBalance() == null ? 0 : account.getBalance();
        int newBalance = balance + changeValue;
        boolean allowNegative = "TASK_REVOKE".equals(bizType);
        if (newBalance < 0 && !allowNegative) {
            throw BusinessException.badRequest("小蜜蜂余额不足");
        }
        LocalDateTime now = LocalDateTime.now();
        account.setBalance(newBalance);
        account.setUpdatedAt(now);
        accountMapper.updateById(account);

        PointsLog log = new PointsLog();
        log.setUserId(userId);
        log.setChangeValue(changeValue);
        log.setBalanceAfter(newBalance);
        log.setBizType(bizType);
        log.setBizId(bizId);
        log.setRemark(remark);
        log.setCreatedAt(now);
        logMapper.insert(log);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("balance", newBalance);
        result.put("logId", log.getId());
        return result;
    }

    private static long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
