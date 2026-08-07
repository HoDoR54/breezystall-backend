CREATE TABLE tenants
(
    id            UUID                           NOT NULL,
    created_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    name          VARCHAR(255)                   NOT NULL,
    slug          VARCHAR(100)                   NOT NULL,
    status        VARCHAR(255)                   NOT NULL,
    contact_email VARCHAR(255)                   NOT NULL,
    contact_phone VARCHAR(255),
    database_name VARCHAR(255)                   NOT NULL,
    CONSTRAINT pk_tenants PRIMARY KEY (id)
);

ALTER TABLE tenants
    ADD CONSTRAINT uc_tenants_databasename UNIQUE (database_name);

ALTER TABLE tenants
    ADD CONSTRAINT uc_tenants_slug UNIQUE (slug);

CREATE INDEX idx_tenant_slug ON tenants (slug);