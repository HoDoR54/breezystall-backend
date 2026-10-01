package com.supplychain.tenant.rbac;

import java.util.UUID;

/**
 * Fixed identifiers for reference data inserted by
 * {@code db/migration/tenant/V1__create_tenant_rbac_tables.sql}. These must stay
 * in sync with that migration.
 */
public final class TenantRoles {

    private TenantRoles() {
    }

    public static final UUID ROOT_ROLE_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    public static final String ROOT_ROLE_NAME = "ROOT";
}
