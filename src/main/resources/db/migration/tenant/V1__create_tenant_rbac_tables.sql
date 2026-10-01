CREATE TABLE tenant_permissions
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP(6) WITHOUT TIME ZONE,
    resource    VARCHAR(100)                   NOT NULL,
    action      VARCHAR(50)                    NOT NULL,
    description VARCHAR(255),
    CONSTRAINT pk_tenant_permissions PRIMARY KEY (id)
);

CREATE TABLE tenant_roles
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    deleted_at  TIMESTAMP(6) WITHOUT TIME ZONE,
    name        VARCHAR(100)                   NOT NULL,
    description VARCHAR(255),
    system      BOOLEAN                        NOT NULL,
    active      BOOLEAN                        NOT NULL,
    CONSTRAINT pk_tenant_roles PRIMARY KEY (id)
);

CREATE TABLE tenant_users
(
    id             UUID                           NOT NULL,
    created_by     UUID,
    updated_by     UUID,
    created_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    deleted_at     TIMESTAMP(6) WITHOUT TIME ZONE,
    first_name     VARCHAR(100)                   NOT NULL,
    last_name      VARCHAR(100)                   NOT NULL,
    email          VARCHAR(255)                   NOT NULL,
    password_hash  VARCHAR(255)                   NOT NULL,
    role_id        UUID                           NOT NULL,
    enabled        BOOLEAN                        NOT NULL,
    email_verified BOOLEAN                        NOT NULL,
    CONSTRAINT pk_tenant_users PRIMARY KEY (id)
);

CREATE TABLE tenant_role_permissions
(
    id            UUID                           NOT NULL,
    created_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    deleted_at    TIMESTAMP(6) WITHOUT TIME ZONE,
    role_id       UUID                           NOT NULL,
    permission_id UUID                           NOT NULL,
    CONSTRAINT pk_tenant_role_permissions PRIMARY KEY (id)
);

ALTER TABLE tenant_permissions
    ADD CONSTRAINT uc_tenant_permissions_resource_action UNIQUE (resource, action);

ALTER TABLE tenant_roles
    ADD CONSTRAINT uc_tenant_roles_name UNIQUE (name);

ALTER TABLE tenant_users
    ADD CONSTRAINT uc_tenant_users_email UNIQUE (email);

ALTER TABLE tenant_role_permissions
    ADD CONSTRAINT uc_tenant_role_permissions_role_permission UNIQUE (role_id, permission_id);

ALTER TABLE tenant_users
    ADD CONSTRAINT FK_TENANT_USERS_ON_ROLE
        FOREIGN KEY (role_id) REFERENCES tenant_roles (id);

ALTER TABLE tenant_role_permissions
    ADD CONSTRAINT FK_TENANT_ROLE_PERMISSIONS_ON_PERMISSION
        FOREIGN KEY (permission_id) REFERENCES tenant_permissions (id);

ALTER TABLE tenant_role_permissions
    ADD CONSTRAINT FK_TENANT_ROLE_PERMISSIONS_ON_ROLE
        FOREIGN KEY (role_id) REFERENCES tenant_roles (id);

CREATE INDEX idx_tenant_users_role ON tenant_users (role_id);

-- Reference data. Ids are fixed so the Java side can address the ROOT role
-- without a lookup; they must not collide with generated UUIDs.
INSERT INTO tenant_permissions (id, created_at, updated_at, resource, action, description)
VALUES ('00000000-0000-0000-0000-000000000101', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_user', 'create', 'Allows creating tenant users.'),
       ('00000000-0000-0000-0000-000000000102', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_user', 'read', 'Allows viewing tenant users.'),
       ('00000000-0000-0000-0000-000000000103', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_user', 'update', 'Allows updating tenant user information.'),
       ('00000000-0000-0000-0000-000000000104', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_user', 'delete', 'Allows soft deleting tenant users.');

INSERT INTO tenant_roles (id, created_at, updated_at, name, description, system, active)
VALUES ('00000000-0000-0000-0000-000000000001', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ROOT', 'Tenant root administrator with every tenant scoped permission.', TRUE,
        TRUE);

INSERT INTO tenant_role_permissions (id, created_at, updated_at, role_id, permission_id)
VALUES ('00000000-0000-0000-0000-000000000201', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000101'),
       ('00000000-0000-0000-0000-000000000202', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000102'),
       ('00000000-0000-0000-0000-000000000203', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000103'),
       ('00000000-0000-0000-0000-000000000204', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000104');
