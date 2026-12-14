package com.fengplus.shop.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.shop.dto.ExchangeRequest;
import com.fengplus.shop.dto.OrderItem;
import com.fengplus.shop.dto.OrderPageResponse;
import com.fengplus.shop.service.ExchangeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exchanges")
public class ExchangeController {

    private final ExchangeService exchangeService;

    public ExchangeController(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }

    @PostMapping
    public ApiResponse<OrderItem> create(@Valid @RequestBody ExchangeRequest request) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> result = exchangeService.createOrder(
                userId, request.goodsId(), request.remark());
        return ApiResponse.ok(OrderItem.from(result));
    }

    @GetMapping
    public ApiResponse<OrderPageResponse> list(
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "10") int size) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> data = exchangeService.listMyOrders(userId, page, size);
        List<OrderItem> items = new ArrayList<>();
        if (data.get("items") instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> map) {
                    items.add(OrderItem.from(castMap(map)));
                }
            }
        }
        OrderPageResponse response = new OrderPageResponse(
                items,
                longValue(data.get("total")),
                intValue(data.get("page")),
                intValue(data.get("size"))
        );
        return ApiResponse.ok(response);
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
