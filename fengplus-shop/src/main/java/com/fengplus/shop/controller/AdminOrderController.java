package com.fengplus.shop.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.shop.dto.AdminOrderItem;
import com.fengplus.shop.dto.AdminOrderPageResponse;
import com.fengplus.shop.dto.OrderItem;
import com.fengplus.shop.dto.UpdateOrderStatusRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import com.fengplus.shop.service.ExchangeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final ExchangeService exchangeService;

    public AdminOrderController(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }

    @GetMapping
    public ApiResponse<AdminOrderPageResponse> list(
            @RequestParam(required = false, defaultValue = "") String status,
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "10") int size) {
        Map<String, Object> data = exchangeService.listAdminOrders(status, keyword, page, size);
        List<AdminOrderItem> items = new ArrayList<>();
        if (data.get("items") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> map) {
                    items.add(AdminOrderItem.from(castMap(map)));
                }
            }
        }
        AdminOrderPageResponse response = new AdminOrderPageResponse(
                items,
                longValue(data.get("total")),
                intValue(data.get("page")),
                intValue(data.get("size"))
        );
        return ApiResponse.ok(response);
    }

    @PutMapping("/{id}/deliver")
    public ApiResponse<OrderItem> deliver(@PathVariable Long id) {
        return ApiResponse.ok(OrderItem.from(exchangeService.deliver(id)));
    }

    @PutMapping("/{id}/cancel")
    public ApiResponse<OrderItem> cancel(@PathVariable Long id) {
        return ApiResponse.ok(OrderItem.from(exchangeService.cancel(id)));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<OrderItem> updateStatus(@PathVariable Long id,
                                               @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ApiResponse.ok(OrderItem.from(exchangeService.updateStatus(id, request.status())));
    }

    @PutMapping("/{id}/mail/resend")
    public ApiResponse<Map<String, Object>> resendMail(@PathVariable Long id) {
        return ApiResponse.ok(exchangeService.resendMail(id));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }

    private static long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
