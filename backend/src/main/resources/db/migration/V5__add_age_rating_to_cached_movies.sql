-- V5: carry the age rating (TMDB certification) on the compact catalog row so
-- the movie card renders "12+ / 16+ / 18+" without a second provider call.

ALTER TABLE cached_movies
    ADD COLUMN age_rating VARCHAR(10);

COMMENT ON COLUMN cached_movies.age_rating IS 'Certification label from TMDB release_dates (RU preferred, then US), e.g. "16+", "PG-13". NULL when the provider has no data.';
