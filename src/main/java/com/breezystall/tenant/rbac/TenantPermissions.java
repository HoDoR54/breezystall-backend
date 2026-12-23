package com.breezystall.tenant.rbac;

/**
 * Permission strings for tenant-scoped authorities. These are the values
 * checked by {@code @RequirePermission} and carried in the tenant access token.
 *
 * <p>Unlike {@link com.breezystall.platform.rbac.PlatformPermissions}, the rows
 * behind these keys live in each tenant database (seeded by
 * {@code V1__create_tenant_rbac_tables.sql}), not in the master database.
 */
public final class TenantPermissions {

    private TenantPermissions() {
    }

    private static final String TENANT_USER = "tenant_user";

    private static final String TENANT_ROLE = "tenant_role";

    private static final String TENANT_FILE = "tenant_file";

    public static final String TENANT_USER_CREATE =
            TENANT_USER + ":create";

    public static final String TENANT_USER_READ =
            TENANT_USER + ":read";

    public static final String TENANT_USER_UPDATE =
            TENANT_USER + ":update";

    public static final String TENANT_USER_DELETE =
            TENANT_USER + ":delete";

    public static final String TENANT_ROLE_CREATE =
            TENANT_ROLE + ":create";

    public static final String TENANT_ROLE_READ =
            TENANT_ROLE + ":read";

    public static final String TENANT_ROLE_UPDATE =
            TENANT_ROLE + ":update";

    public static final String TENANT_ROLE_DELETE =
            TENANT_ROLE + ":delete";

    public static final String TENANT_FILE_CREATE =
            TENANT_FILE + ":create";
}
