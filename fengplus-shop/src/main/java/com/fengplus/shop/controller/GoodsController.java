package com.fengplus.shop.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.shop.dto.GoodsItem;
import com.fengplus.shop.service.GoodsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private final GoodsService goodsService;

    public GoodsController(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    @GetMapping
    public ApiResponse<List<GoodsItem>> list() {
        List<GoodsItem> items = new ArrayList<>();
        for (Map<String, Object> row : goodsService.listOnShelf()) {
            items.add(GoodsItem.from(row));
        }
        return ApiResponse.ok(items);
    }
}
