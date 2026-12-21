package com.breezystall.platform.tenant.adapter;

import com.breezystall.common.infrastructure.tenant.TenantContext;
import com.breezystall.common.infrastructure.tenant.TenantLookupService;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.exception.TenantAccessException;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.enums.TenantStatus;
import com.breezystall.platform.tenant.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TenantLookupServiceImpl implements TenantLookupService {

    private final TenantRepository tenantRepository;

    @Override
    @Transactional(readOnly = true)
    public TenantContext resolveActiveTenant(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> ResourceNotFoundException.of("Tenant", tenantId, "TENANT_NOT_FOUND"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw TenantAccessException.notActive(tenant.getSlug(), tenant.getStatus().name());
        }

        return TenantContext.builder()
                .tenantId(tenant.getId())
                .slug(tenant.getSlug())
                .databaseName(tenant.getDatabaseName())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TenantContext resolveActiveTenantBySlug(String slug) {
        Tenant tenant = tenantRepository.findBySlug(slug)
                .orElseThrow(() -> ResourceNotFoundException.of("Tenant", slug, "TENANT_NOT_FOUND"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw TenantAccessException.notActive(tenant.getSlug(), tenant.getStatus().name());
        }

        return TenantContext.builder()
                .tenantId(tenant.getId())
                .slug(tenant.getSlug())
                .databaseName(tenant.getDatabaseName())
                .build();
    }
}