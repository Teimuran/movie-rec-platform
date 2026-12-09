package com.movierec.platform.catalog.dto;

public record BackdropImageDto(
        String filePath,
        String previewUrl,
        String fullUrl
) {
}
