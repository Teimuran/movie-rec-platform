-- V2: compact movie catalog with weighted Russian full-text search.
-- Heavy cast/crew payloads live in the 1-to-1 `movie_credits` table so that
-- catalog scans do not pollute the PostgreSQL buffer cache with TOASTed data.

CREATE TABLE cached_movies (
    id                 BIGINT PRIMARY KEY,
    title              VARCHAR(500)             NOT NULL,
    original_title     VARCHAR(500),
    overview           TEXT,
    release_year       SMALLINT,
    rating             NUMERIC(3, 1),
    poster_path        VARCHAR(500),
    director           VARCHAR(255),
    collection_id      BIGINT,
    collection_name    VARCHAR(255),
    top_cast           JSONB                    NOT NULL DEFAULT '[]'::jsonb,
    backdrops          JSONB                    NOT NULL DEFAULT '[]'::jsonb,
    trailer_youtube_id VARCHAR(20),
    genres             JSONB                    NOT NULL DEFAULT '[]'::jsonb,
    search_vector      TSVECTOR,
    cached_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_movies_rating CHECK (rating IS NULL OR (rating >= 0 AND rating <= 10)),
    CONSTRAINT chk_movies_release_year CHECK (release_year IS NULL OR (release_year >= 1888 AND release_year <= 2100)),
    CONSTRAINT chk_movies_trailer_id CHECK (trailer_youtube_id IS NULL OR char_length(trailer_youtube_id) = 11)
);

COMMENT ON TABLE cached_movies IS 'Compact TMDB movie catalog (~4.7 KB/row). Media binaries are never stored; only CDN paths and YouTube IDs.';
COMMENT ON COLUMN cached_movies.poster_path IS 'Relative TMDB path; the frontend builds https://image.tmdb.org/t/p/w500/{poster_path}.';
COMMENT ON COLUMN cached_movies.backdrops IS 'JSON array of relative TMDB backdrop paths (JSONB, TOAST-compressed when large).';
COMMENT ON COLUMN cached_movies.top_cast IS 'JSON array of the top-10 cast members used for search and implicit preferences.';
COMMENT ON COLUMN cached_movies.trailer_youtube_id IS '11-character YouTube video ID, embedded client-side (zero-proxy architecture).';

-- Weighted Russian full-text search:
--   A -> title + original title
--   B -> director
--   C -> top cast names
CREATE OR REPLACE FUNCTION movies_search_vector_update()
    RETURNS TRIGGER
    LANGUAGE plpgsql
AS
$$
BEGIN
    NEW.search_vector :=
        setweight(to_tsvector('russian', coalesce(NEW.title, '') || ' ' || coalesce(NEW.original_title, '')), 'A')
        ||
        setweight(to_tsvector('russian', coalesce(NEW.director, '')), 'B')
        ||
        setweight(to_tsvector('russian', coalesce(NEW.top_cast::text, '')), 'C');
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_movies_search_vector
    BEFORE INSERT OR UPDATE OF title, original_title, director, top_cast
    ON cached_movies
    FOR EACH ROW
EXECUTE FUNCTION movies_search_vector_update();

CREATE INDEX idx_movies_fts ON cached_movies USING gin (search_vector);
CREATE INDEX idx_movies_collection_id ON cached_movies (collection_id) WHERE collection_id IS NOT NULL;
CREATE INDEX idx_movies_rating_desc ON cached_movies (rating DESC);

-- 1-to-1 vertical partition: full cast/crew arrays are large and only needed
-- on the movie detail page, where PostgreSQL TOAST compression applies.
CREATE TABLE movie_credits (
    movie_id   BIGINT PRIMARY KEY REFERENCES cached_movies (id) ON DELETE CASCADE,
    cast_data  JSONB                    NOT NULL DEFAULT '[]'::jsonb,
    crew_data  JSONB                    NOT NULL DEFAULT '{}'::jsonb,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE movie_credits IS 'Full cast/crew payloads split 1-to-1 from cached_movies to keep the catalog compact.';

ALTER TABLE movie_credits ALTER COLUMN cast_data SET STORAGE EXTENDED;
ALTER TABLE movie_credits ALTER COLUMN crew_data SET STORAGE EXTENDED;
