package com.movierec.platform.integration.model;

import com.movierec.platform.catalog.entity.CachedMovie;

import java.util.List;

/**
 * Collection metadata and its movies as returned by an external provider.
 */
public record ExternalCollection(
        Long id,
        String name,
        List<CachedMovie> movies
) {

    public ExternalCollection {
        movies = movies == null ? List.of() : List.copyOf(movies);
    }
}
