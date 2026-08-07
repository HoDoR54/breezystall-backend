package com.supplychain.common.infrastructure.tenant;

import java.util.UUID;

public interface TenantLookupService {
    TenantContext resolveActiveTenant(UUID tenantId);
}