-- V4: collaborative rooms, movie decks, partitioned swipe votes and matches.

CREATE TABLE room_sessions (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pin_code       VARCHAR(12)              NOT NULL,
    host_user_id   UUID                     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    deck_source    VARCHAR(32)              NOT NULL,
    collection_id  BIGINT,
    genre_filters  JSONB                    NOT NULL DEFAULT '[]'::jsonb,
    status         VARCHAR(32)              NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    expires_at     TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT uq_room_sessions_pin_code UNIQUE (pin_code),
    CONSTRAINT chk_room_sessions_deck_source CHECK (deck_source IN ('ALGORITHMIC', 'COLLECTION', 'TOP_RATED')),
    CONSTRAINT chk_room_sessions_status CHECK (status IN ('ACTIVE', 'FINISHED', 'EXPIRED')),
    CONSTRAINT chk_room_sessions_expires_at CHECK (expires_at > created_at)
);

COMMENT ON TABLE room_sessions IS 'Collaborative selection rooms (2-6 participants) addressed by a short unique PIN code.';

CREATE INDEX idx_room_sessions_host_user_id ON room_sessions (host_user_id);
CREATE INDEX idx_room_sessions_status_expires_at ON room_sessions (status, expires_at);

CREATE TABLE session_participants (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id UUID                     NOT NULL REFERENCES room_sessions (id) ON DELETE CASCADE,
    user_id    UUID                     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    joined_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_session_participants_session_user UNIQUE (session_id, user_id)
);

CREATE INDEX idx_session_participants_user_id ON session_participants (user_id);

CREATE TABLE session_movie_deck (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id     UUID     NOT NULL REFERENCES room_sessions (id) ON DELETE CASCADE,
    movie_id       BIGINT   NOT NULL REFERENCES cached_movies (id) ON DELETE CASCADE,
    sequence_order SMALLINT NOT NULL,

    CONSTRAINT uq_session_movie_deck_order UNIQUE (session_id, sequence_order),
    CONSTRAINT uq_session_movie_deck_movie UNIQUE (session_id, movie_id),
    CONSTRAINT chk_session_movie_deck_order CHECK (sequence_order > 0)
);

CREATE INDEX idx_session_movie_deck_movie_id ON session_movie_deck (movie_id);

-- Votes are range-partitioned by month so the 90-day retention policy can be
-- enforced with instant `DROP TABLE` of whole expired partitions.
CREATE TABLE session_votes (
    id             UUID                     NOT NULL DEFAULT gen_random_uuid(),
    participant_id UUID                     NOT NULL REFERENCES session_participants (id) ON DELETE CASCADE,
    deck_movie_id  UUID                     NOT NULL REFERENCES session_movie_deck (id) ON DELETE CASCADE,
    vote           VARCHAR(16)              NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_session_votes PRIMARY KEY (id, created_at),
    CONSTRAINT chk_session_votes_vote CHECK (vote IN ('LIKE', 'DISLIKE'))
) PARTITION BY RANGE (created_at);

COMMENT ON TABLE session_votes IS 'Monthly range-partitioned swipe votes. Partition key must be part of the primary key.';

CREATE INDEX idx_session_votes_participant_created ON session_votes (participant_id, created_at DESC);
CREATE INDEX idx_session_votes_deck_movie ON session_votes (deck_movie_id);
CREATE INDEX idx_session_votes_created_at ON session_votes (created_at);

-- Create the current month plus the next three months dynamically so the
-- migration remains correct regardless of when it is first applied (UTC).
DO
$$
    DECLARE
        range_start DATE := date_trunc('month', (NOW() AT TIME ZONE 'UTC'))::DATE;
        part_start  DATE;
        part_end    DATE;
        part_name   TEXT;
    BEGIN
        FOR month_offset IN 0..3
            LOOP
                part_start := (range_start + make_interval(months => month_offset))::DATE;
                part_end := (part_start + INTERVAL '1 month')::DATE;
                part_name := format('session_votes_%s', to_char(part_start, 'YYYY_MM'));

                EXECUTE format(
                        'CREATE TABLE IF NOT EXISTS %I PARTITION OF session_votes FOR VALUES FROM (%L) TO (%L)',
                        part_name, part_start, part_end
                        );
            END LOOP;
    END;
$$;

-- Catch-all partition: future months are accepted here until a maintenance
-- job (later stage) attaches dedicated monthly partitions.
CREATE TABLE session_votes_default PARTITION OF session_votes DEFAULT;

CREATE TABLE session_matches (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id       UUID                     NOT NULL REFERENCES room_sessions (id) ON DELETE CASCADE,
    matched_movie_id BIGINT                   NOT NULL REFERENCES cached_movies (id) ON DELETE CASCADE,
    matched_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_session_matches_session UNIQUE (session_id)
);

CREATE INDEX idx_session_matches_movie_id ON session_matches (matched_movie_id);
