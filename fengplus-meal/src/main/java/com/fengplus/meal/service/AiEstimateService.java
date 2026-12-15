package com.fengplus.meal.service;

import java.util.List;
import java.util.Map;

public interface AiEstimateService {

    Map<String, Object> estimate(Long userId, List<Map<String, Object>> fileDataList);

    Map<String, Object> adminUsage(int limit);
}
