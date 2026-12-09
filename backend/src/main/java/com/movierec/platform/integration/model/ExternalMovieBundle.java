package com.movierec.platform.integration.model;

import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.entity.MovieCredit;

/**
 * A fully hydrated movie plus its 1-to-1 credits payload.
 */
public record ExternalMovieBundle(
        CachedMovie movie,
        MovieCredit credit
) {
}
