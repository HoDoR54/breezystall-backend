package com.scm.platform.tenant.service;

import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.platform.tenant.dto.req.CreateTenantRequest;
import com.scm.platform.tenant.dto.req.UpdateTenantRequest;
import com.scm.platform.tenant.dto.res.MigrationCatalogEntry;
import com.scm.platform.tenant.dto.res.TenantCreatedResponse;
import com.scm.platform.tenant.dto.res.TenantMigrationResponse;
import com.scm.platform.tenant.dto.res.TenantResponse;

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