package com.fengplus.system.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateAdminRequest(@NotNull(message = "管理员标志不能为空") Boolean isAdmin) {
}
