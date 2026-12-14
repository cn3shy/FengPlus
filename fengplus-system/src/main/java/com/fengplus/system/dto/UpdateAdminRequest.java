package com.fengplus.system.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record UpdateAdminRequest(
        @NotNull(message = "管理员标志不能为空")
        @JsonProperty("isAdmin")
        @JsonAlias("admin")
        Boolean isAdmin) {
}
