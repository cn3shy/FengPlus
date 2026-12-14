package com.fengplus.system.service;

import java.time.LocalDate;
import java.util.Map;

public interface UserService {

    Map<String, Object> loginOrCreateUser(String sub, String username, String nickname,
                                          String avatarUrl, String email);

    Map<String, Object> findAuthUser(Long userId);

    Map<String, Object> listUsers(String keyword, int page, int size);

    void updateStatus(Long operatorId, Long userId, String status);

    void updateAdmin(Long operatorId, Long userId, boolean admin);

    void deleteUser(Long operatorId, Long userId);

    Map<String, Object> touchStreak(Long userId, LocalDate recordDate);

    Map<String, Object> getDashboard();
}
