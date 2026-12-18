package com.fengplus.shop.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.shop.dto.MailConfigRequest;
import com.fengplus.shop.dto.MailTestRequest;
import com.fengplus.shop.service.MailConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/mail")
public class AdminMailController {

    private final MailConfigService configService;

    public AdminMailController(MailConfigService configService) {
        this.configService = configService;
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> getConfig() {
        return ApiResponse.ok(configService.getView());
    }

    @PutMapping("/config")
    public ApiResponse<Map<String, Object>> saveConfig(
            @Valid @RequestBody MailConfigRequest request) {
        return ApiResponse.ok(configService.save(request));
    }

    @PostMapping("/test")
    public ApiResponse<Void> sendTest(@Valid @RequestBody MailTestRequest request) {
        configService.sendTest(request.recipient());
        return ApiResponse.ok();
    }
}
