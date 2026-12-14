package com.fengplus.meal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "deepseek")
public record DeepSeekProperties(
        String baseUrl,
        String apiKey,
        String model
) {

    public String normalizedBaseUrl() {
        String value = baseUrl == null || baseUrl.isBlank()
                ? "https://api.deepseek.com" : baseUrl.trim();
        return value.replaceAll("/+$", "");
    }

    public String modelOrDefault() {
        return model == null || model.isBlank() ? "deepseek-chat" : model.trim();
    }
}
