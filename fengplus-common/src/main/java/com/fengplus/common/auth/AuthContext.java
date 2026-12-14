package com.fengplus.common.auth;

import com.fengplus.common.exception.BusinessException;

/**
 * 当前请求的登录用户信息，由登录拦截器写入并在请求结束时清理。
 */
public final class AuthContext {

    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(Long userId, boolean admin) {
        HOLDER.set(new CurrentUser(userId, admin));
    }

    public static CurrentUser get() {
        return HOLDER.get();
    }

    public static Long requireUserId() {
        CurrentUser current = HOLDER.get();
        if (current == null) {
            throw BusinessException.unauthorized("请先登录");
        }
        return current.userId();
    }

    public static boolean isAdmin() {
        CurrentUser current = HOLDER.get();
        return current != null && current.admin();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public record CurrentUser(Long userId, boolean admin) {
    }
}
