package com.fengplus.system.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shyid")
public record ShyIdProperties(
        String issuer,
        String clientId,
        String clientSecret
) {

    public String issuerBase() {
        return issuer == null ? "" : issuer.replaceAll("/+$", "");
    }
}
