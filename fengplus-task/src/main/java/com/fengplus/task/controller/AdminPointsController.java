package com.fengplus.task.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.task.dto.AdjustPointsRequest;
import com.fengplus.task.dto.BalanceResponse;
import com.fengplus.task.service.PointsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/points")
public class AdminPointsController {

    private final PointsService pointsService;

    public AdminPointsController(PointsService pointsService) {
        this.pointsService = pointsService;
    }

    @PostMapping("/adjust")
    public ApiResponse<BalanceResponse> adjust(@Valid @RequestBody AdjustPointsRequest request) {
        Map<String, Object> result = pointsService.adjust(
                request.userId(), request.changeValue(), request.remark());
        int balance = result.get("balance") instanceof Number number ? number.intValue() : 0;
        return ApiResponse.ok(new BalanceResponse(balance));
    }
}
