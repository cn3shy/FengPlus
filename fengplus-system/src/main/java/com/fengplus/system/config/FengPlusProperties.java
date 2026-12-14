package com.fengplus.system.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fp")
public record FengPlusProperties(
        String baseUrl,
        String frontendUrl,
        String adminUrl,
        String initAdminUsername,
        String uploadDir,
        String sessionSecret,
        String cookieName
) {

    public String frontendBaseUrl() {
        String base = (frontendUrl == null || frontendUrl.isBlank()) ? baseUrl : frontendUrl;
        return base == null ? "" : base.replaceAll("/+$", "");
    }

    public String adminBaseUrl() {
        if (adminUrl != null && !adminUrl.isBlank()) {
            return adminUrl.trim().replaceAll("/+$", "");
        }
        return frontendBaseUrl() + "/admin";
    }

    public String callbackUrl() {
        String base = baseUrl == null ? "" : baseUrl.replaceAll("/+$", "");
        return base + "/api/auth/callback";
    }

    public boolean cookieSecure() {
        return baseUrl != null && baseUrl.startsWith("https://");
    }

    public String cookieNameOrDefault() {
        return (cookieName == null || cookieName.isBlank()) ? "FP_SESSION" : cookieName;
    }
}
