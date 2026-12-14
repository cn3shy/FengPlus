package com.fengplus.system.dto;

public record FileUploadResponse(
        Long id,
        String url,
        String originalName,
        String contentType,
        long size
) {
}
