CREATE TABLE platform_refresh_tokens
(
    id         UUID                           NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id    UUID                           NOT NULL,
    token_hash VARCHAR(255)                   NOT NULL,
    expires_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    revoked    BOOLEAN                        NOT NULL,
    CONSTRAINT pk_platform_refresh_tokens PRIMARY KEY (id)
);

ALTER TABLE platform_refresh_tokens
    ADD CONSTRAINT uc_platform_refresh_tokens_token_hash UNIQUE (token_hash);

CREATE UNIQUE INDEX idx_refresh_token_hash ON platform_refresh_tokens (token_hash);

ALTER TABLE platform_refresh_tokens
    ADD CONSTRAINT FK_PLATFORM_REFRESH_TOKENS_ON_USER FOREIGN KEY (user_id) REFERENCES platform_users (id);

CREATE INDEX idx_refresh_token_user ON platform_refresh_tokens (user_id);