-- V3: personal tracking (watched / watch later / favorites) and reviews.

CREATE TABLE user_movie_interactions (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID                     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    movie_id   BIGINT                   NOT NULL REFERENCES cached_movies (id) ON DELETE CASCADE,
    status     VARCHAR(32)              NOT NULL,
    rating     SMALLINT,
    review     TEXT,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_interactions_status CHECK (status IN ('WATCHED', 'WATCHING_LATER', 'FAVORITE')),
    CONSTRAINT chk_interactions_rating CHECK (rating IS NULL OR (rating >= 1 AND rating <= 10))
);

COMMENT ON TABLE user_movie_interactions IS 'Implicit taste-profile source: ratings >= 8 or FAVORITE status feed recommendations.';

-- Mandatory one-interaction-per-user-per-movie guard.
CREATE UNIQUE INDEX idx_user_movie_unique ON user_movie_interactions (user_id, movie_id);

CREATE INDEX idx_interactions_movie_id ON user_movie_interactions (movie_id);
CREATE INDEX idx_interactions_user_status ON user_movie_interactions (user_id, status);

CREATE TABLE movie_reviews (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID                     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    movie_id   BIGINT                   NOT NULL REFERENCES cached_movies (id) ON DELETE CASCADE,
    content    TEXT                     NOT NULL,
    rating     SMALLINT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_reviews_rating CHECK (rating IS NULL OR (rating >= 1 AND rating <= 10))
);

COMMENT ON TABLE movie_reviews IS 'Free-text user reviews attached to a movie.';

CREATE INDEX idx_reviews_movie_created ON movie_reviews (movie_id, created_at DESC);
CREATE INDEX idx_reviews_user_id ON movie_reviews (user_id);
