CREATE TABLE platform_permissions
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    resource    VARCHAR(100)                   NOT NULL,
    action      VARCHAR(50)                    NOT NULL,
    description VARCHAR(255),
    CONSTRAINT pk_platform_permissions PRIMARY KEY (id)
);

CREATE TABLE platform_roles
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    name        VARCHAR(100)                   NOT NULL,
    description VARCHAR(255),
    system      BOOLEAN                        NOT NULL,
    active      BOOLEAN                        NOT NULL,
    CONSTRAINT pk_platform_roles PRIMARY KEY (id)
);

CREATE TABLE platform_users
(
    id             UUID                           NOT NULL,
    created_by     UUID,
    updated_by     UUID,
    created_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    first_name     VARCHAR(100)                   NOT NULL,
    last_name      VARCHAR(100)                   NOT NULL,
    email          VARCHAR(255)                   NOT NULL,
    password_hash  VARCHAR(255)                   NOT NULL,
    role_id        UUID                           NOT NULL,
    enabled        BOOLEAN                        NOT NULL,
    email_verified BOOLEAN                        NOT NULL,
    CONSTRAINT pk_platform_users PRIMARY KEY (id)
);

CREATE TABLE platform_role_permissions
(
    id            UUID                           NOT NULL,
    role_id       UUID                           NOT NULL,
    permission_id UUID                           NOT NULL,
    created_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_platform_role_permissions PRIMARY KEY (id)
);

ALTER TABLE platform_role_permissions
    ADD CONSTRAINT uc_platform_role_permissions_role_permission UNIQUE (role_id, permission_id);

ALTER TABLE platform_permissions
    ADD CONSTRAINT uc_platform_permissions_resource_action UNIQUE (resource, action);

ALTER TABLE platform_roles
    ADD CONSTRAINT uc_platform_roles_name UNIQUE (name);

ALTER TABLE platform_users
    ADD CONSTRAINT uc_platform_users_email UNIQUE (email);

ALTER TABLE platform_users
    ADD CONSTRAINT FK_PLATFORM_USERS_ON_ROLE
        FOREIGN KEY (role_id) REFERENCES platform_roles (id);

ALTER TABLE platform_role_permissions
    ADD CONSTRAINT FK_ROLE_PERMISSIONS_ON_PERMISSION
        FOREIGN KEY (permission_id) REFERENCES platform_permissions (id);

ALTER TABLE platform_role_permissions
    ADD CONSTRAINT FK_ROLE_PERMISSIONS_ON_ROLE
        FOREIGN KEY (role_id) REFERENCES platform_roles (id);