package com.supplychain.tenant.user.service;

import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.tenant.user.dto.req.CreateTenantUserRequest;
import com.supplychain.tenant.user.dto.req.UpdateTenantUserRequest;
import com.supplychain.tenant.user.dto.res.TenantUserResponse;
import com.supplychain.tenant.user.entity.TenantUser;

import java.util.Optional;
import java.util.UUID;

public interface TenantUserService {

    TenantUserResponse create(CreateTenantUserRequest request);

    TenantUserResponse getById(UUID userId);

    PageResponseDto<TenantUserResponse> getAll(PageRequestDto pageRequest);

    TenantUserResponse update(
            UUID userId,
            UpdateTenantUserRequest request
    );

    void softDelete(UUID userId);

    Optional<TenantUser> findById(UUID userId);

    /** Role-eager variant of {@link #findById} for paths that map the user outside a transaction. */
    Optional<TenantUser> findByIdWithRole(UUID userId);

    Optional<TenantUser> findByEmail(String email);

    boolean existsByEmail(String email);
}
