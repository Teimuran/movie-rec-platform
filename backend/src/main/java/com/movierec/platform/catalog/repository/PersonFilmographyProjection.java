package com.movierec.platform.catalog.repository;

import java.math.BigDecimal;

/**
 * Projection for a person's filmography aggregated from cached movies and JSONB
 * credits.
 */
public interface PersonFilmographyProjection {

    Long getMovieId();

    String getTitle();

    String getOriginalTitle();

    Short getReleaseYear();

    BigDecimal getRating();

    String getPosterPath();

    String getRole();
}
