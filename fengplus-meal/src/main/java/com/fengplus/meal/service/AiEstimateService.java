package com.fengplus.meal.service;

import java.util.Map;

public interface AiEstimateService {

    Map<String, Object> estimate(Long userId, Map<String, Object> fileData);

    Map<String, Object> adminUsage(int limit);
}
