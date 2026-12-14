-- Refresh tokens for tenant users (mirrors platform_refresh_tokens, but lives
-- in each tenant database) and the tenant_role permission set.

CREATE TABLE tenant_refresh_tokens
(
    id         UUID                           NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id    UUID                           NOT NULL,
    token_hash VARCHAR(255)                   NOT NULL,
    expires_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    revoked    BOOLEAN                        NOT NULL,
    revoked_at TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT pk_tenant_refresh_tokens PRIMARY KEY (id)
);

ALTER TABLE tenant_refresh_tokens
    ADD CONSTRAINT uc_tenant_refresh_tokens_token_hash UNIQUE (token_hash);

CREATE UNIQUE INDEX idx_tenant_refresh_token_hash ON tenant_refresh_tokens (token_hash);

ALTER TABLE tenant_refresh_tokens
    ADD CONSTRAINT FK_TENANT_REFRESH_TOKENS_ON_USER FOREIGN KEY (user_id) REFERENCES tenant_users (id);

CREATE INDEX idx_tenant_refresh_token_user ON tenant_refresh_tokens (user_id);

-- Role management permissions, granted to ROOT like the tenant_user set.
INSERT INTO tenant_permissions (id, created_at, updated_at, resource, action, description)
VALUES ('00000000-0000-0000-0000-000000000105', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_role', 'create', 'Allows creating tenant roles.'),
       ('00000000-0000-0000-0000-000000000106', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_role', 'read', 'Allows viewing tenant roles and the permission catalog.'),
       ('00000000-0000-0000-0000-000000000107', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_role', 'update', 'Allows updating tenant roles and their permissions.'),
       ('00000000-0000-0000-0000-000000000108', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_role', 'delete', 'Allows deleting tenant roles.');

INSERT INTO tenant_role_permissions (id, created_at, updated_at, role_id, permission_id)
VALUES ('00000000-0000-0000-0000-000000000205', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000105'),
       ('00000000-0000-0000-0000-000000000206', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000106'),
       ('00000000-0000-0000-0000-000000000207', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000107'),
       ('00000000-0000-0000-0000-000000000208', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000108');
