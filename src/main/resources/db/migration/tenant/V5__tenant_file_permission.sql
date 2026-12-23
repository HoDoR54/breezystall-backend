-- File upload permission for tenant-scoped object storage endpoints.
-- Granted to ROOT like the existing tenant_user/tenant_role permission sets.

INSERT INTO tenant_permissions (id, created_at, updated_at, resource, action, description)
VALUES ('00000000-0000-0000-0000-000000000109', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'tenant_file', 'create', 'Allows uploading files to tenant object storage.');

INSERT INTO tenant_role_permissions (id, created_at, updated_at, role_id, permission_id)
VALUES ('00000000-0000-0000-0000-000000000209', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000109');
