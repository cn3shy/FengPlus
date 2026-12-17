package com.fengplus.shop.service;

import java.util.Map;

public interface GachaService {

    Map<String, Object> getPublicInfo();

    Map<String, Object> draw(Long userId, String requestId);

    Map<String, Object> getAdminConfig();

    Map<String, Object> updateAdminConfig(Long adminId, boolean enabled, int drawCost);
}
