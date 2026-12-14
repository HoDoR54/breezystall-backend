package com.supplychain.tenant.user.service.impl;

import com.supplychain.common.shared.exception.DuplicateResourceException;
import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.common.shared.util.PageMapper;
import com.supplychain.common.shared.util.PageableUtils;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.rbac.service.TenantRoleService;
import com.supplychain.tenant.user.dto.req.CreateTenantUserRequest;
import com.supplychain.tenant.user.dto.req.UpdateTenantUserRequest;
import com.supplychain.tenant.user.dto.res.TenantUserResponse;
import com.supplychain.tenant.user.entity.TenantUser;
import com.supplychain.tenant.user.mapper.TenantUserMapper;
import com.supplychain.tenant.user.repository.TenantUserRepository;
import com.supplychain.tenant.user.service.TenantUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Reads and writes {@link TenantUser} against whichever database the current
 * tenant context routes to. There is no master-side counterpart of these rows,
 * so the {@link TenantUserRepository} is only ever usable from a request that
 * already carries a tenant context.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TenantUserServiceImpl implements TenantUserService {

    private static final String USER_NOT_FOUND = "TENANT_USER_NOT_FOUND";

    private static final String EMAIL_ALREADY_EXISTS = "TENANT_USER_EMAIL_ALREADY_EXISTS";

    private final TenantUserRepository tenantUserRepository;
    private final TenantUserMapper tenantUserMapper;
    private final TenantRoleService tenantRoleService;
    private final PasswordEncoder passwordEncoder;


    @Override
    public TenantUserResponse create(CreateTenantUserRequest request) {

        if (isEmailTaken(request.getEmail())) {
            throw DuplicateResourceException.of(
                    "user email",
                    request.getEmail(),
                    EMAIL_ALREADY_EXISTS
            );
        }

        TenantRole role =
                tenantRoleService.findById(request.getRoleId());

        TenantUser user = TenantUser.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .passwordHash(
                        passwordEncoder.encode(request.getPassword())
                )
                .role(role)
                .enabled(true)
                .emailVerified(true)
                .build();


        return tenantUserMapper.toResponse(
                tenantUserRepository.save(user)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public TenantUserResponse getById(UUID userId) {

        return tenantUserMapper.toResponse(
                findUser(userId)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<TenantUserResponse> getAll(
            PageRequestDto pageRequest
    ) {

        return PageMapper.from(
                tenantUserRepository
                        .findAll(PageableUtils.from(pageRequest))
                        .map(tenantUserMapper::toResponse)
        );
    }


    @Override
    public TenantUserResponse update(
            UUID userId,
            UpdateTenantUserRequest request
    ) {

        TenantUser user =
                findUser(userId);

        if (!user.getEmail().equalsIgnoreCase(request.getEmail())
                && isEmailTaken(request.getEmail())) {
            throw DuplicateResourceException.of(
                    "user email",
                    request.getEmail(),
                    EMAIL_ALREADY_EXISTS
            );
        }

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setRole(
                tenantRoleService.findById(request.getRoleId())
        );

        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }


        return tenantUserMapper.toResponse(
                tenantUserRepository.save(user)
        );
    }


    /**
     * Marks the row deleted instead of removing it. The
     * {@code @SQLRestriction} on {@link TenantUser} hides it from every
     * subsequent query, so it reads as a 404 afterwards.
     */
    @Override
    public void softDelete(UUID userId) {

        TenantUser user =
                findUser(userId);

        user.softDelete();
        user.setEnabled(false);

        tenantUserRepository.save(user);
    }


    @Override
    @Transactional(readOnly = true)
    public Optional<TenantUser> findById(UUID userId) {
        return tenantUserRepository.findById(userId);
    }


    @Override
    @Transactional(readOnly = true)
    public Optional<TenantUser> findByIdWithRole(UUID userId) {
        return tenantUserRepository.findByIdWithRole(userId);
    }


    @Override
    @Transactional(readOnly = true)
    public Optional<TenantUser> findByEmail(String email) {

        return tenantUserRepository.findByEmail(email);
    }


    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {

        return isEmailTaken(email);
    }


    private boolean isEmailTaken(String email) {
        return tenantUserRepository.existsByEmailIncludingDeleted(email);
    }


    private TenantUser findUser(UUID userId) {

        return tenantUserRepository.findById(userId)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantUser",
                                userId,
                                USER_NOT_FOUND
                        )
                );
    }
}
