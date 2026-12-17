package com.fengplus.shop.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.shop.dto.GachaDrawRequest;
import com.fengplus.shop.service.GachaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/gacha")
public class GachaController {

    private final GachaService gachaService;

    public GachaController(GachaService gachaService) {
        this.gachaService = gachaService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> info() {
        return ApiResponse.ok(gachaService.getPublicInfo());
    }

    @PostMapping("/draw")
    public ApiResponse<Map<String, Object>> draw(@Valid @RequestBody GachaDrawRequest request) {
        Long userId = AuthContext.requireUserId();
        return ApiResponse.ok(gachaService.draw(userId, request.requestId()));
    }
}
