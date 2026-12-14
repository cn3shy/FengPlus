package com.fengplus.task.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.task.dto.BalanceResponse;
import com.fengplus.task.dto.PointsLogItem;
import com.fengplus.task.dto.PointsLogPageResponse;
import com.fengplus.task.service.PointsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/points")
public class PointsController {

    private final PointsService pointsService;

    public PointsController(PointsService pointsService) {
        this.pointsService = pointsService;
    }

    @GetMapping("/balance")
    public ApiResponse<BalanceResponse> balance() {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = pointsService.getBalance(userId);
        return ApiResponse.ok(new BalanceResponse(intValue(data.get("balance"))));
    }

    @GetMapping("/logs")
    public ApiResponse<PointsLogPageResponse> logs(
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = pointsService.listLogs(userId, page, size);
        List<PointsLogItem> items = new ArrayList<>();
        if (data.get("items") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> item) {
                    items.add(new PointsLogItem(
                            longValue(item.get("id")),
                            intValue(item.get("changeValue")),
                            intValue(item.get("balanceAfter")),
                            stringValue(item.get("bizType")),
                            longValue(item.get("bizId")),
                            stringValue(item.get("remark")),
                            stringValue(item.get("createdAt"))
                    ));
                }
            }
        }
        PointsLogPageResponse response = new PointsLogPageResponse(
                items,
                longValue(data.get("total")),
                intValue(data.get("page")),
                intValue(data.get("size"))
        );
        return ApiResponse.ok(response);
    }

    private static Long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
