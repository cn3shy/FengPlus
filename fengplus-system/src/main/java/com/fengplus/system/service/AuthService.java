package com.fengplus.system.service;

import java.util.Map;

public interface AuthService {

    String beginLogin(String redirectPath);

    Map<String, Object> completeLogin(String code, String state);

    String createSession(Long userId);

    Long resolveUserId(String cookieValue);

    void logout(String cookieValue);

    void clearUserSessions(Long userId);
}
