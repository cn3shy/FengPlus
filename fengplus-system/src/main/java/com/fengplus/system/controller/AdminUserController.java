package com.fengplus.system.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.system.dto.AdminUserItem;
import com.fengplus.system.dto.AdminUserPageResponse;
import com.fengplus.system.dto.DashboardResponse;
import com.fengplus.system.dto.UpdateAdminRequest;
import com.fengplus.system.dto.UpdateStatusRequest;
import com.fengplus.system.service.AuthService;
import com.fengplus.system.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminUserController {

    private final UserService userService;
    private final AuthService authService;

    public AdminUserController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<DashboardResponse> dashboard() {
        Map<String, Object> data = userService.getDashboard();
        DashboardResponse response = new DashboardResponse(
                longValue(data.get("userCount")),
                longValue(data.get("mealCount")),
                longValue(data.get("todayMealCount")),
                longValue(data.get("todayCalorie")),
                decimalValue(data.get("todayCost"))
        );
        return ApiResponse.ok(response);
    }

    @GetMapping("/users")
    public ApiResponse<AdminUserPageResponse> users(
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "10") int size) {
        Map<String, Object> result = userService.listUsers(keyword, page, size);
        List<Map<String, Object>> rawItems = castList(result.get("items"));
        List<AdminUserItem> items = new ArrayList<>();
        for (Map<String, Object> raw : rawItems) {
            items.add(new AdminUserItem(
                    longValue(raw.get("id")),
                    stringValue(raw.get("username")),
                    stringValue(raw.get("nickname")),
                    stringValue(raw.get("avatarUrl")),
                    stringValue(raw.get("email")),
                    Boolean.TRUE.equals(raw.get("isAdmin")),
                    stringValue(raw.get("status")),
                    intValue(raw.get("streakDays")),
                    intValue(raw.get("balance")),
                    stringValue(raw.get("createdAt"))
            ));
        }
        AdminUserPageResponse response = new AdminUserPageResponse(
                items,
                longValue(result.get("total")),
                intValue(result.get("page")),
                intValue(result.get("size"))
        );
        return ApiResponse.ok(response);
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody UpdateStatusRequest request) {
        userService.updateStatus(AuthContext.requireUserId(), id, request.status());
        return ApiResponse.ok();
    }

    @PutMapping("/users/{id}/admin")
    public ApiResponse<Void> updateAdmin(@PathVariable Long id,
                                         @Valid @RequestBody UpdateAdminRequest request) {
        userService.updateAdmin(AuthContext.requireUserId(), id, Boolean.TRUE.equals(request.isAdmin()));
        return ApiResponse.ok();
    }

    @DeleteMapping("/users/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(AuthContext.requireUserId(), id);
        authService.clearUserSessions(id);
        return ApiResponse.ok();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> castList(Object value) {
        return value instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    private static long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static BigDecimal decimalValue(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
