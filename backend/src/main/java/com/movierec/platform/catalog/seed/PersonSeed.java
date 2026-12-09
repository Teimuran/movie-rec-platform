package com.movierec.platform.catalog.seed;

/**
 * Rich local profile used when the external person API is unavailable.
 */
public record PersonSeed(
        Long id,
        String name,
        String photo,
        String biography,
        String birthday,
        String knownForDepartment
) {
}
