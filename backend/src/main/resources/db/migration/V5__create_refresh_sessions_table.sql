CREATE TABLE refresh_sessions
(
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES user_accounts (id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);

CREATE INDEX idx_refresh_sessions_user_id
    ON refresh_sessions (user_id);