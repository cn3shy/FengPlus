package com.fengplus.task.dto;

import java.util.Map;

public record LeaderboardEntry(
        Long rank,
        Long userId,
        String nickname,
        String avatarUrl,
        Integer balance
) {

    public static LeaderboardEntry from(Map<?, ?> map) {
        return new LeaderboardEntry(
                longValue(map.get("rankNo")),
                longValue(map.get("userId")),
                stringValue(map.get("nickname")),
                stringValue(map.get("avatarUrl")),
                intValue(map.get("balance"))
        );
    }

    private static Long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
