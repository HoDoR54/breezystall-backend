CREATE TABLE features
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    code        VARCHAR(100)                   NOT NULL,
    name        VARCHAR(255)                   NOT NULL,
    category    VARCHAR(100),
    description TEXT,
    active      BOOLEAN                        NOT NULL,
    CONSTRAINT pk_features PRIMARY KEY (id)
);

ALTER TABLE features
    ADD CONSTRAINT uc_features_code UNIQUE (code);

CREATE TABLE plans
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    slug        VARCHAR(100)                   NOT NULL,
    name        VARCHAR(255)                   NOT NULL,
    description TEXT,
    trial_days  INTEGER,
    active      BOOLEAN                        NOT NULL,
    sort_order  INTEGER                        NOT NULL,
    CONSTRAINT pk_plans PRIMARY KEY (id)
);

ALTER TABLE plans
    ADD CONSTRAINT uc_plans_slug UNIQUE (slug);

CREATE TABLE plan_prices
(
    id         UUID                           NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    plan_id    UUID                           NOT NULL,
    interval   VARCHAR(20)                    NOT NULL,
    amount     BIGINT                         NOT NULL,
    currency   VARCHAR(3)                     NOT NULL,
    active     BOOLEAN                        NOT NULL,
    CONSTRAINT pk_plan_prices PRIMARY KEY (id),
    CONSTRAINT fk_plan_prices_plan FOREIGN KEY (plan_id) REFERENCES plans (id)
);

ALTER TABLE plan_prices
    ADD CONSTRAINT uc_plan_prices_plan_interval UNIQUE (plan_id, interval);

CREATE TABLE plan_features
(
    id          UUID                           NOT NULL,
    created_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    plan_id     UUID                           NOT NULL,
    feature_id  UUID                           NOT NULL,
    limit_value BIGINT,
    config      JSONB,
    CONSTRAINT pk_plan_features PRIMARY KEY (id),
    CONSTRAINT fk_plan_features_plan FOREIGN KEY (plan_id) REFERENCES plans (id),
    CONSTRAINT fk_plan_features_feature FOREIGN KEY (feature_id) REFERENCES features (id)
);

ALTER TABLE plan_features
    ADD CONSTRAINT uc_plan_features_plan_feature UNIQUE (plan_id, feature_id);

CREATE TABLE tenant_subscriptions
(
    id                   UUID                           NOT NULL,
    created_at           TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at           TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    tenant_id            UUID                           NOT NULL,
    plan_id              UUID                           NOT NULL,
    plan_price_id        UUID                           NOT NULL,
    status               VARCHAR(30)                    NOT NULL,
    trial_ends_at        TIMESTAMP(6) WITHOUT TIME ZONE,
    current_period_start TIMESTAMP(6) WITHOUT TIME ZONE,
    current_period_end   TIMESTAMP(6) WITHOUT TIME ZONE,
    cancel_at_period_end BOOLEAN                        NOT NULL,
    started_at           TIMESTAMP(6) WITHOUT TIME ZONE,
    ended_at             TIMESTAMP(6) WITHOUT TIME ZONE,
    notes                TEXT,
    CONSTRAINT pk_tenant_subscriptions PRIMARY KEY (id),
    CONSTRAINT fk_tenant_subscriptions_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id),
    CONSTRAINT fk_tenant_subscriptions_plan FOREIGN KEY (plan_id) REFERENCES plans (id),
    CONSTRAINT fk_tenant_subscriptions_price FOREIGN KEY (plan_price_id) REFERENCES plan_prices (id)
);

CREATE INDEX idx_tenant_subscriptions_tenant ON tenant_subscriptions (tenant_id);

CREATE INDEX idx_tenant_subscriptions_status ON tenant_subscriptions (status);

-- Starter feature catalog. Codes are the stable keys referenced by plan_features;
-- admins manage the catalog via /platform/features. Ids are fixed so they can be
-- addressed without a lookup; they must not collide with generated UUIDs.
INSERT INTO features (id, created_at, updated_at, code, name, category, description, active)
VALUES ('00000000-0000-0000-0000-000000000301', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'USER_MANAGEMENT', 'User Management', 'core', 'Create and manage tenant user accounts.', TRUE),
       ('00000000-0000-0000-0000-000000000302', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ROLE_MANAGEMENT', 'Role Management', 'core', 'Custom roles and granular permission assignment (RBAC).', TRUE),
       ('00000000-0000-0000-0000-000000000303', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'TWO_FACTOR_AUTH', 'Two-Factor Authentication', 'security', 'Optional TOTP two-factor authentication for tenant users.', TRUE),
       ('00000000-0000-0000-0000-000000000304', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ANALYTICS', 'Analytics & Reporting', 'insights', 'Dashboards, reports and business analytics.', TRUE),
       ('00000000-0000-0000-0000-000000000305', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'API_ACCESS', 'API Access', 'integration', 'Programmatic access to tenant APIs.', TRUE);
