package com.supplychain.tenant.rbac.service;

import com.supplychain.common.shared.exception.BusinessException;
import com.supplychain.common.shared.exception.DuplicateResourceException;
import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.common.shared.util.PageMapper;
import com.supplychain.common.shared.util.PageableUtils;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.tenant.rbac.TenantRoles;
import com.supplychain.tenant.rbac.dto.req.CreateTenantRoleRequest;
import com.supplychain.tenant.rbac.dto.req.UpdateTenantRoleRequest;
import com.supplychain.tenant.rbac.dto.res.TenantRoleResponse;
import com.supplychain.tenant.rbac.entity.TenantPermission;
import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.rbac.entity.TenantRolePermission;
import com.supplychain.tenant.rbac.mapper.TenantRoleMapper;
import com.supplychain.tenant.rbac.repository.TenantPermissionRepository;
import com.supplychain.tenant.rbac.repository.TenantRolePermissionRepository;
import com.supplychain.tenant.rbac.repository.TenantRoleRepository;
import com.supplychain.tenant.user.repository.TenantUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Role management inside the tenant database. Provisioning still resolves the
 * ROOT role through {@link #findRootRole()} — that path must keep working
 * while the tenant context is being set manually.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TenantRoleService {

    private static final String ROLE_NOT_FOUND = "TENANT_ROLE_NOT_FOUND";

    private static final String ROLE_NAME_TAKEN = "TENANT_ROLE_NAME_ALREADY_EXISTS";

    private static final String SYSTEM_ROLE_IMMUTABLE = "TENANT_ROLE_SYSTEM_IMMUTABLE";

    private static final String ROLE_IN_USE = "TENANT_ROLE_IN_USE";

    private static final String PERMISSION_NOT_FOUND = "TENANT_PERMISSION_NOT_FOUND";

    private final TenantRoleRepository tenantRoleRepository;
    private final TenantRolePermissionRepository tenantRolePermissionRepository;
    private final TenantPermissionRepository tenantPermissionRepository;
    private final TenantUserRepository tenantUserRepository;
    private final TenantRoleMapper tenantRoleMapper;


    @Transactional(readOnly = true)
    public TenantRole findById(UUID roleId) {

        return tenantRoleRepository.findById(roleId)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantRole",
                                roleId,
                                ROLE_NOT_FOUND
                        )
                );
    }


    @Transactional(readOnly = true)
    public TenantRole findByName(String name) {

        return tenantRoleRepository.findByName(name)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantRole",
                                name,
                                ROLE_NOT_FOUND
                        )
                );
    }


    /**
     * The ROOT role is inserted by the tenant migration, so it is resolved by
     * its fixed id rather than by name lookup.
     */
    @Transactional(readOnly = true)
    public TenantRole findRootRole() {

        return tenantRoleRepository.findById(TenantRoles.ROOT_ROLE_ID)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantRole",
                                TenantRoles.ROOT_ROLE_NAME,
                                ROLE_NOT_FOUND
                        )
                );
    }


    // ---------- role management ----------

    @Transactional(readOnly = true)
    public PageResponseDto<TenantRoleResponse> getAll(PageRequestDto pageRequest) {

        Pageable pageable = PageableUtils.from(pageRequest);

        Page<TenantRole> page = tenantRoleRepository.findAll(pageable);

        return PageMapper.from(
                page.map(this::toResponse)
        );
    }


    @Transactional(readOnly = true)
    public TenantRoleResponse getById(UUID roleId) {

        return toResponse(findById(roleId));
    }


    public TenantRoleResponse create(CreateTenantRoleRequest request) {

        if (tenantRoleRepository.existsByNameIncludingDeleted(request.getName())) {
            throw DuplicateResourceException.of(
                    "role name",
                    request.getName(),
                    ROLE_NAME_TAKEN
            );
        }

        TenantRole role = TenantRole.builder()
                .name(request.getName())
                .description(request.getDescription())
                .system(false)
                .active(true)
                .build();

        TenantRole saved = tenantRoleRepository.save(role);

        replacePermissions(saved, request.getPermissionIds());

        return toResponse(saved);
    }


    public TenantRoleResponse update(
            UUID roleId,
            UpdateTenantRoleRequest request
    ) {

        TenantRole role = findById(roleId);

        if (!role.getName().equals(request.getName())
                && tenantRoleRepository.existsByNameIncludingDeleted(request.getName())) {
            throw DuplicateResourceException.of(
                    "role name",
                    request.getName(),
                    ROLE_NAME_TAKEN
            );
        }

        role.setName(request.getName());
        role.setDescription(request.getDescription());

        if (request.getActive() != null) {
            role.setActive(request.getActive());
        }

        if (request.getPermissionIds() != null) {
            if (role.isSystem()) {
                throw new BusinessException(
                        "Permissions of a system role cannot be modified",
                        SYSTEM_ROLE_IMMUTABLE
                );
            }
            replacePermissions(role, request.getPermissionIds());
        }

        return toResponse(tenantRoleRepository.save(role));
    }


    public void delete(UUID roleId) {

        TenantRole role = findById(roleId);

        if (role.isSystem()) {
            throw new BusinessException(
                    "System roles cannot be deleted",
                    SYSTEM_ROLE_IMMUTABLE
            );
        }

        if (tenantUserRepository.existsByRole(role)) {
            throw new BusinessException(
                    "Role is still assigned to users",
                    ROLE_IN_USE
            );
        }

        role.softDelete();
        tenantRoleRepository.save(role);
    }


    // ---------- internals ----------

    private TenantRoleResponse toResponse(TenantRole role) {

        List<TenantPermission> permissions =
                tenantRolePermissionRepository.findPermissionsByRole(role);

        return tenantRoleMapper.toResponse(role, permissions);
    }


    private void replacePermissions(TenantRole role, Set<UUID> permissionIds) {

        tenantRolePermissionRepository.deleteByRole(role);

        if (permissionIds == null || permissionIds.isEmpty()) {
            return;
        }

        List<TenantPermission> permissions =
                tenantPermissionRepository.findAllById(permissionIds);

        if (permissions.size() != permissionIds.size()) {
            throw new ResourceNotFoundException(
                    "One or more tenant permissions were not found",
                    PERMISSION_NOT_FOUND
            );
        }

        Set<UUID> foundIds = permissions.stream()
                .map(TenantPermission::getId)
                .collect(Collectors.toSet());

        if (!foundIds.equals(permissionIds)) {
            throw new ResourceNotFoundException(
                    "One or more tenant permissions were not found",
                    PERMISSION_NOT_FOUND
            );
        }

        for (TenantPermission permission : permissions) {
            tenantRolePermissionRepository.save(
                    TenantRolePermission.builder()
                            .role(role)
                            .permission(permission)
                            .build()
            );
        }
    }
}
