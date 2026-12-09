package com.movierec.platform.catalog.dto;

/**
 * Director entry (with photo) inside categorized crew data.
 */
public record DirectorDto(
        Long id,
        String name,
        String photo
) {
}
