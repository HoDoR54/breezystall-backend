-- First-login password reset flag for tenant users. Accounts created with a
-- temporary/admin-issued password must set a new one on first login; existing
-- rows default to FALSE so current users are not forced.

ALTER TABLE tenant_users
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
