package com.breezystall.platform.tenant.service;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.tenant.dto.req.CreateTenantRequest;
import com.breezystall.platform.tenant.dto.req.UpdateTenantRequest;
import com.breezystall.platform.tenant.dto.res.MigrationCatalogEntry;
import com.breezystall.platform.tenant.dto.res.TenantCreatedResponse;
import com.breezystall.platform.tenant.dto.res.TenantMigrationResponse;
import com.breezystall.platform.tenant.dto.res.TenantResponse;

import java.util.List;
import java.util.UUID;

public interface TenantService {

    TenantCreatedResponse create(CreateTenantRequest request);

    TenantResponse getById(UUID tenantId);

    PageResponseDto<TenantResponse> getAll(PageRequestDto pageRequest);

    TenantResponse update(
            UUID tenantId,
            UpdateTenantRequest request
    );

    void suspend(UUID tenantId);

    void unsuspend(UUID tenantId);

    TenantResponse migrate(UUID tenantId);

    List<TenantMigrationResponse> getMigrations(UUID tenantId);

    List<MigrationCatalogEntry> getMigrationCatalog();
}