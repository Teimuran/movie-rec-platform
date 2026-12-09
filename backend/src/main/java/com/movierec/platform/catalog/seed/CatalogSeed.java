package com.movierec.platform.catalog.seed;

import java.util.List;

public record CatalogSeed(List<SeedMovie> movies) {

    public CatalogSeed {
        movies = movies == null ? List.of() : List.copyOf(movies);
    }
}
