package com.supplychain.common.infrastructure.tenant;

import java.util.UUID;

public interface TenantLookupService {

    TenantContext resolveActiveTenant(UUID tenantId);

    /**
     * Slug-based counterpart of {@link #resolveActiveTenant(UUID)}, for callers
     * that identify the tenant before a token exists (e.g. login). Both resolve
     * against the master database, so they must be called with no tenant
     * context set.
     */
    TenantContext resolveActiveTenantBySlug(String slug);
}
