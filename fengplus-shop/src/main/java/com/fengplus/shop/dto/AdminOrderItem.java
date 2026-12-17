package com.fengplus.shop.dto;

import java.util.Map;

public record AdminOrderItem(
        Long id,
        String orderNo,
        Long userId,
        String username,
        String nickname,
        Long goodsId,
        String goodsName,
        String goodsImageUrl,
        Integer pointsCost,
        Integer originalPointsCost,
        String source,
        String status,
        String remark,
        String createdAt
) {

    public static AdminOrderItem from(Map<String, Object> map) {
        return new AdminOrderItem(
                longValue(map.get("id")),
                stringValue(map.get("orderNo")),
                longValue(map.get("userId")),
                stringValue(map.get("username")),
                stringValue(map.get("nickname")),
                longValue(map.get("goodsId")),
                stringValue(map.get("goodsName")),
                stringValue(map.get("goodsImageUrl")),
                intValue(map.get("pointsCost")),
                intValue(map.get("originalPointsCost")),
                stringValue(map.get("source")),
                stringValue(map.get("status")),
                stringValue(map.get("remark")),
                stringValue(map.get("createdAt"))
        );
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
