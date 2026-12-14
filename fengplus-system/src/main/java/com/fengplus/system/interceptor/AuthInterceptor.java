package com.fengplus.system.interceptor;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.system.config.FengPlusProperties;
import com.fengplus.system.service.AuthService;
import com.fengplus.system.service.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;
    private final UserService userService;
    private final FengPlusProperties properties;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(AuthService authService, UserService userService,
                           FengPlusProperties properties, ObjectMapper objectMapper) {
        this.authService = authService;
        this.userService = userService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        String cookieValue = readCookie(request);
        Long userId = cookieValue == null ? null : authService.resolveUserId(cookieValue);
        if (userId == null) {
            writeError(response, HttpStatus.UNAUTHORIZED, "请先登录");
            return false;
        }
        Map<String, Object> user = userService.findAuthUser(userId);
        if (user == null) {
            writeError(response, HttpStatus.UNAUTHORIZED, "请先登录");
            return false;
        }
        if ("DISABLED".equals(user.get("status"))) {
            authService.logout(cookieValue);
            writeError(response, HttpStatus.FORBIDDEN, "账号已被禁用");
            return false;
        }
        AuthContext.set(userId, Boolean.TRUE.equals(user.get("isAdmin")));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception exception) {
        AuthContext.clear();
    }

    private String readCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String name = properties.cookieNameOrDefault();
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws Exception {
        response.setStatus(status.value());
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.fail(status.value(), message)));
    }
}
