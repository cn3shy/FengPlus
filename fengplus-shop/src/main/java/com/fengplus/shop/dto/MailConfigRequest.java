package com.fengplus.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MailConfigRequest(
        Boolean enabled,
        @NotBlank @Size(max = 255) String host,
        @Min(1) @Max(65535) Integer port,
        @NotBlank String securityMode,
        @Size(max = 255) String username,
        @Size(max = 1024) String password,
        @NotBlank @Size(max = 255) String fromAddress,
        @Size(max = 128) String fromName,
        @NotBlank @Size(max = 255) String recipientAddress
) {
}
