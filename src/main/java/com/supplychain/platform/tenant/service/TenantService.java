package com.supplychain.platform.tenant.service;

import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.platform.tenant.dto.req.CreateTenantRequest;
import com.supplychain.platform.tenant.dto.req.UpdateTenantRequest;
import com.supplychain.platform.tenant.dto.res.TenantCreatedResponse;
import com.supplychain.platform.tenant.dto.res.TenantResponse;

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
}