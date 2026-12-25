package com.fengplus.system.service;

import java.time.LocalDate;
import java.util.Map;

public interface UserService {

    Map<String, Object> loginOrCreateUser(String sub, String username, String nickname,
                                          String avatarUrl, String email, String shyidRoles);

    Map<String, Object> findAuthUser(Long userId);

    Map<String, Object> listUsers(String keyword, int page, int size);

    void updateStatus(Long operatorId, Long userId, String status);


    void deleteUser(Long operatorId, Long userId);

    Map<String, Object> recalculateStreak(Long userId);

    void recalculateAllStreaks();

    Map<String, Object> getDashboard();
}
