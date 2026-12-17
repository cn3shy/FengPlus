package com.fengplus.shop.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.shop.dto.GachaConfigRequest;
import com.fengplus.shop.service.GachaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/gacha")
public class AdminGachaController {

    private final GachaService gachaService;

    public AdminGachaController(GachaService gachaService) {
        this.gachaService = gachaService;
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> config() {
        return ApiResponse.ok(gachaService.getAdminConfig());
    }

    @PutMapping("/config")
    public ApiResponse<Map<String, Object>> updateConfig(
            @Valid @RequestBody GachaConfigRequest request) {
        Long adminId = AuthContext.requireUserId();
        return ApiResponse.ok(gachaService.updateAdminConfig(
                adminId, request.enabled(), request.drawCost()));
    }
}
