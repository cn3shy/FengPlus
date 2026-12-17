package com.fengplus.shop.dto;

import java.util.Map;

public record GoodsItem(
        Long id,
        String name,
        String description,
        String imageUrl,
        Integer price,
        Integer stock,
        Integer drawWeight,
        String status,
        String createdAt,
        String updatedAt
) {

    public static GoodsItem from(Map<String, Object> map) {
        return new GoodsItem(
                longValue(map.get("id")),
                stringValue(map.get("name")),
                stringValue(map.get("description")),
                stringValue(map.get("imageUrl")),
                intValue(map.get("price")),
                intValue(map.get("stock")),
                intValue(map.get("drawWeight")),
                stringValue(map.get("status")),
                stringValue(map.get("createdAt")),
                stringValue(map.get("updatedAt"))
        );
    }

    private static Long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static Integer intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
