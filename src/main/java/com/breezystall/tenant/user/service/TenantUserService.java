package com.breezystall.tenant.user.service;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.tenant.user.dto.req.CreateTenantUserRequest;
import com.breezystall.tenant.user.dto.req.UpdateTenantUserRequest;
import com.breezystall.tenant.user.dto.res.TenantUserResponse;
import com.breezystall.tenant.user.entity.TenantUser;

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

    /** Replaces the user's password hash after the caller has verified identity. */
    void updatePassword(UUID userId, String newPassword);

    Optional<TenantUser> findById(UUID userId);

    /** Role-eager variant of {@link #findById} for paths that map the user outside a transaction. */
    Optional<TenantUser> findByIdWithRole(UUID userId);

    Optional<TenantUser> findByEmail(String email);

    boolean existsByEmail(String email);
}
