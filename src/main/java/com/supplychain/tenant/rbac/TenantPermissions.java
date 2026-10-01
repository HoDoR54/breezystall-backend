package com.supplychain.tenant.rbac;

/**
 * Permission strings for tenant-scoped authorities. These are the values
 * checked by {@code @RequirePermission} and carried in the tenant access token.
 *
 * <p>Unlike {@link com.supplychain.platform.rbac.PlatformPermissions}, the rows
 * behind these keys live in each tenant database (seeded by
 * {@code V1__create_tenant_rbac_tables.sql}), not in the master database.
 */
public final class TenantPermissions {

    private TenantPermissions() {
    }

    private static final String TENANT_USER = "tenant_user";

    public static final String TENANT_USER_CREATE =
            TENANT_USER + ":create";

    public static final String TENANT_USER_READ =
            TENANT_USER + ":read";

    public static final String TENANT_USER_UPDATE =
            TENANT_USER + ":update";

    public static final String TENANT_USER_DELETE =
            TENANT_USER + ":delete";
}
