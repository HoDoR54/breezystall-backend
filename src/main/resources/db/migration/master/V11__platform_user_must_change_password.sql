-- First-login password reset flag for platform users. Admin-created accounts
-- start with a temporary password and must set a new one before normal APIs
-- are usable; bootstrap/system accounts keep FALSE.

ALTER TABLE platform_users
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
