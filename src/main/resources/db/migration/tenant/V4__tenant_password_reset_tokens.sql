-- Single-use password reset tokens for tenant users. Mirrors
-- tenant_refresh_tokens: raw token is never stored, only its SHA-256 hash.

CREATE TABLE tenant_password_reset_tokens
(
    id             UUID                           NOT NULL,
    created_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id        UUID                           NOT NULL,
    token_hash     VARCHAR(255)                   NOT NULL,
    expires_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    used_at        TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT pk_tenant_password_reset_tokens PRIMARY KEY (id)
);

ALTER TABLE tenant_password_reset_tokens
    ADD CONSTRAINT uc_tenant_password_reset_tokens_token_hash UNIQUE (token_hash);

CREATE INDEX idx_tenant_password_reset_token_user ON tenant_password_reset_tokens (user_id);

ALTER TABLE tenant_password_reset_tokens
    ADD CONSTRAINT FK_TENANT_PASSWORD_RESET_TOKENS_ON_USER FOREIGN KEY (user_id) REFERENCES tenant_users (id);
