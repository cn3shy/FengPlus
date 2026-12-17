package com.fengplus.task.service;

import java.util.Map;

public interface PointsService {

    Map<String, Object> getBalance(Long userId);

    Map<String, Object> getBalanceForUpdate(Long userId);

    Map<String, Object> listLogs(Long userId, int page, int size);

    Map<String, Object> adjust(Long userId, int changeValue, String remark);

    Map<String, Object> change(Long userId, int changeValue, String bizType, Long bizId, String remark);
}
