package com.fengplus.system.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.system.config.FengPlusProperties;
import com.fengplus.system.dto.MeResponse;
import com.fengplus.system.service.AuthService;
import com.fengplus.system.service.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final UserService userService;
    private final FengPlusProperties properties;

    public AuthController(AuthService authService, UserService userService,
                          FengPlusProperties properties) {
        this.authService = authService;
        this.userService = userService;
        this.properties = properties;
    }

    @GetMapping("/login")
    public ResponseEntity<Void> login(@RequestParam(required = false) String redirect) {
        String url = authService.beginLogin(redirect);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }

    @GetMapping("/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error) {
        String frontend = properties.frontendBaseUrl();
        if (error != null && !error.isBlank()) {
            return redirectWithError("登录已取消或失败");
        }
        try {
            Map<String, Object> user = authService.completeLogin(code, state);
            String redirectPath = user.get("redirect") == null ? "" : String.valueOf(user.get("redirect"));
            boolean adminTarget = redirectPath.equals("/admin") || redirectPath.startsWith("/admin/");
            boolean isAdmin = Boolean.TRUE.equals(user.get("isAdmin"));
            if (adminTarget && !isAdmin) {
                return redirectAdminWithError("仅管理员可以登录管理端");
            }
            Long userId = ((Number) user.get("id")).longValue();
            String cookieValue = authService.createSession(userId);
            ResponseCookie cookie = ResponseCookie.from(properties.cookieNameOrDefault(), cookieValue)
                    .httpOnly(true)
                    .secure(properties.cookieSecure())
                    .sameSite("Lax")
                    .path("/")
                    .maxAge(Duration.ofDays(7))
                    .build();
            String target;
            if (adminTarget) {
                String suffix = redirectPath.substring("/admin".length());
                if (suffix.isEmpty()) {
                    suffix = "/";
                }
                target = properties.adminBaseUrl() + suffix;
            } else if (isAdmin) {
                // 管理员不允许进入移动端，统一跳转到管理端
                target = properties.adminBaseUrl() + "/";
            } else if (redirectPath.startsWith("/")) {
                target = frontend + redirectPath;
            } else {
                target = frontend + "/";
            }
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .location(URI.create(target))
                    .build();
        } catch (BusinessException exception) {
            log.warn("Login callback failed: {}", exception.getMessage());
            return redirectWithError(exception.getMessage());
        }
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        String cookieValue = readSessionCookie(request);
        if (cookieValue != null) {
            authService.logout(cookieValue);
        }
        ResponseCookie cookie = ResponseCookie.from(properties.cookieNameOrDefault(), "")
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ApiResponse.ok();
    }

    @GetMapping("/me")
    public ApiResponse<MeResponse> me() {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> user = userService.findAuthUser(userId);
        if (user == null) {
            throw BusinessException.unauthorized("请先登录");
        }
        MeResponse response = new MeResponse(
                ((Number) user.get("id")).longValue(),
                stringValue(user.get("username")),
                stringValue(user.get("nickname")),
                stringValue(user.get("avatarUrl")),
                stringValue(user.get("email")),
                rolesValue(user.get("roles")),
                Boolean.TRUE.equals(user.get("isAdmin")),
                stringValue(user.get("status")),
                intValue(user.get("streakDays"))
        );
        return ApiResponse.ok(response);
    }

    @SuppressWarnings("unchecked")
    private static List<String> rolesValue(Object value) {
        if (!(value instanceof List<?> list)) return List.of("USER");
        return list.stream().map(String::valueOf).toList();
    }

    private ResponseEntity<Void> redirectWithError(String message) {
        String frontend = properties.frontendBaseUrl();
        String encoded = URLEncoder.encode(message == null ? "登录失败，请重试" : message,
                StandardCharsets.UTF_8);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(frontend + "/?authError=" + encoded))
                .build();
    }

    private ResponseEntity<Void> redirectAdminWithError(String message) {
        String encoded = URLEncoder.encode(message == null ? "登录失败，请重试" : message,
                StandardCharsets.UTF_8);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(properties.adminBaseUrl() + "/login?authError=" + encoded))
                .build();
    }

    private String readSessionCookie(HttpServletRequest request) {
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

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
