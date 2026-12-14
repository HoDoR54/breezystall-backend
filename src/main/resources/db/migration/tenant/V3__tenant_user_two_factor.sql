-- Per-user opt-in two-factor authentication for tenant users.
-- two_factor_method is NULL until enrollment completes; totp_secret holds the
-- Base32 secret for the GOOGLE_AUTHENTICATOR channel only.

ALTER TABLE tenant_users
    ADD COLUMN two_factor_enabled BOOLEAN      NOT NULL DEFAULT FALSE,
    ADD COLUMN two_factor_method VARCHAR(30),
    ADD COLUMN totp_secret        VARCHAR(64);

-- Email-channel 2FA codes: 6-digit codes stored SHA-256 hashed, single-use,
-- short-lived, attempt-capped. GOOGLE_AUTHENTICATOR codes are verified
-- against totp_secret directly and never touch this table.

CREATE TABLE tenant_two_factor_codes
(
    id             UUID                           NOT NULL,
    created_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id        UUID                           NOT NULL,
    code_hash      VARCHAR(255)                   NOT NULL,
    expires_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    used_at        TIMESTAMP(6) WITHOUT TIME ZONE,
    attempt_count  INTEGER                        NOT NULL DEFAULT 0,
    CONSTRAINT pk_tenant_two_factor_codes PRIMARY KEY (id)
);

ALTER TABLE tenant_two_factor_codes
    ADD CONSTRAINT uc_tenant_two_factor_codes_code_hash UNIQUE (code_hash);

CREATE INDEX idx_tenant_two_factor_code_user ON tenant_two_factor_codes (user_id);

ALTER TABLE tenant_two_factor_codes
    ADD CONSTRAINT FK_TENANT_TWO_FACTOR_CODES_ON_USER FOREIGN KEY (user_id) REFERENCES tenant_users (id);
