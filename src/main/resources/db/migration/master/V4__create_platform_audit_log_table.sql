CREATE TABLE platform_audit_logs
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    request_id  VARCHAR(255)                   NOT NULL,
    user_id     UUID,
    action      VARCHAR(255)                   NOT NULL,
    resource    VARCHAR(255)                   NOT NULL,
    entity_id   UUID,
    description VARCHAR(255),
    success     BOOLEAN                        NOT NULL,
    ip_address  VARCHAR(255),
    user_agent  TEXT,
    metadata    JSONB,
    CONSTRAINT pk_platform_audit_logs PRIMARY KEY (id)
);