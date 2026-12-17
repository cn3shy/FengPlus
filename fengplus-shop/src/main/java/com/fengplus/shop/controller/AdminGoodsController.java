package com.fengplus.shop.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.shop.dto.GoodsItem;
import com.fengplus.shop.dto.GoodsRequest;
import com.fengplus.shop.service.GoodsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/goods")
public class AdminGoodsController {

    private final GoodsService goodsService;

    public AdminGoodsController(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    @GetMapping
    public ApiResponse<List<GoodsItem>> list() {
        List<GoodsItem> items = new ArrayList<>();
        for (Map<String, Object> row : goodsService.listAll()) {
            items.add(GoodsItem.from(row));
        }
        return ApiResponse.ok(items);
    }

    @PostMapping
    public ApiResponse<GoodsItem> create(@Valid @RequestBody GoodsRequest request) {
        return ApiResponse.ok(GoodsItem.from(goodsService.create(toMap(request))));
    }

    @PutMapping("/{id}")
    public ApiResponse<GoodsItem> update(@PathVariable Long id,
                                         @Valid @RequestBody GoodsRequest request) {
        return ApiResponse.ok(GoodsItem.from(goodsService.update(id, toMap(request))));
    }

    private static Map<String, Object> toMap(GoodsRequest request) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", request.name());
        map.put("description", request.description());
        map.put("imageUrl", request.imageUrl());
        map.put("price", request.price());
        map.put("stock", request.stock());
        map.put("drawWeight", request.drawWeight());
        map.put("status", request.status());
        return map;
    }
}
