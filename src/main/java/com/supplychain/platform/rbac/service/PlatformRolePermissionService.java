package com.supplychain.platform.rbac.service;

import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.platform.rbac.dto.req.CreatePlatformRoleRequest;
import com.supplychain.platform.rbac.dto.req.GrantAllPermissionsRequest;
import com.supplychain.platform.rbac.dto.req.GrantPermissionRequest;
import com.supplychain.platform.rbac.entity.PlatformPermission;
import com.supplychain.platform.rbac.entity.PlatformRole;
import com.supplychain.platform.rbac.entity.PlatformRolePermission;
import com.supplychain.platform.rbac.repository.PlatformPermissionRepository;
import com.supplychain.platform.rbac.repository.PlatformRolePermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformRolePermissionService {

    private static final String ROLE_NOT_FOUND = "ROLE_NOT_FOUND";
    private static final String PERMISSION_NOT_FOUND = "PERMISSION_NOT_FOUND";


    private final PlatformPermissionRepository permissionRepository;
    private final PlatformRolePermissionRepository rolePermissionRepository;

    private final PlatformRoleService roleService;


    public PlatformRolePermission save(
            PlatformRolePermission rolePermission
    ) {
        return rolePermissionRepository.save(rolePermission);
    }


    public boolean exists(
            PlatformRole role,
            PlatformPermission permission
    ) {

        return rolePermissionRepository
                .existsByRoleAndPermission(
                        role,
                        permission
                );
    }


    public Set<String> getPermissionKeys(UUID roleId) {

        return Set.copyOf(
                rolePermissionRepository.findPermissionKeysByRoleId(roleId)
        );
    }


    @Transactional
    public void grantAllPermissions(
            GrantAllPermissionsRequest request
    ) {

        PlatformRole role =
                roleService.findById(request.roleId());


        for (PlatformPermission permission : permissionRepository.findAll()) {

            if (exists(role, permission)) {
                continue;
            }


            save(
                    PlatformRolePermission.builder()
                            .role(role)
                            .permission(permission)
                            .build()
            );
        }
    }


    @Transactional
    public void grantPermission(
            GrantPermissionRequest request
    ) {

        PlatformRole role =
                roleService.findById(request.roleId());


        PlatformPermission permission =
                permissionRepository.findById(request.permissionId())
                        .orElseThrow(() ->
                                ResourceNotFoundException.of(
                                        "PlatformPermission",
                                        request.permissionId(),
                                        PERMISSION_NOT_FOUND
                                )
                        );


        if (exists(role, permission)) {
            return;
        }


        save(
                PlatformRolePermission.builder()
                        .role(role)
                        .permission(permission)
                        .build()
        );
    }


    @Transactional
    public void revokePermission(
            UUID roleId,
            UUID permissionId
    ) {

        PlatformRole role =
                roleService.findById(roleId);


        PlatformPermission permission =
                permissionRepository.findById(permissionId)
                        .orElseThrow(() ->
                                ResourceNotFoundException.of(
                                        "PlatformPermission",
                                        permissionId,
                                        PERMISSION_NOT_FOUND
                                )
                        );


        rolePermissionRepository
                .findByRoleAndPermission(role, permission)
                .ifPresent(rolePermissionRepository::delete);
    }

    @Transactional
    public PlatformRole createWithPermissions(
            CreatePlatformRoleRequest request
    ) {

        PlatformRole role = roleService.create(request);

        List<UUID> permissionIds = request.permissionIds();

        if (permissionIds == null || permissionIds.isEmpty()) {
            return role;
        }


        for (UUID permissionId : permissionIds) {

            this.grantPermission(
                    GrantPermissionRequest.builder()
                            .roleId(role.getId())
                            .permissionId(permissionId)
                            .build()
            );
        }


        return role;
    }
}