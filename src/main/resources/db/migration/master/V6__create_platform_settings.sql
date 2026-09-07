CREATE TABLE platform_settings
(
    id          UUID                           NOT NULL,
    created_by  UUID,
    updated_by  UUID,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    key         VARCHAR(150)                   NOT NULL,
    value       TEXT                           NOT NULL,
    description VARCHAR(255),
    CONSTRAINT pk_platform_settings PRIMARY KEY (id)
);

ALTER TABLE platform_settings
    ADD CONSTRAINT uc_platform_settings_key UNIQUE (key);
