-- V1: user accounts and cold-start onboarding preferences.

CREATE TABLE users (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email            VARCHAR(255)             NOT NULL,
    password_hash    VARCHAR(255)             NOT NULL,
    nickname         VARCHAR(100)             NOT NULL,
    role             VARCHAR(32)              NOT NULL DEFAULT 'ROLE_USER',
    preferred_genres JSONB                    NOT NULL DEFAULT '[]'::jsonb,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('ROLE_USER', 'ROLE_ADMIN'))
);

COMMENT ON TABLE users IS 'Registered platform users. Passwords are stored as BCrypt hashes only.';
COMMENT ON COLUMN users.preferred_genres IS 'JSON array of TMDB genre IDs selected during cold-start onboarding.';
