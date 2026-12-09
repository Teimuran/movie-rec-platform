package com.movierec.platform.catalog.dto;

/**
 * Generic categorized crew member (writer, producer, composer, camera).
 */
public record CrewMemberDto(
        Long id,
        String name,
        String job
) {
}
