package com.breezystall.platform.rbac.service;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.rbac.dto.req.CreatePlatformRoleRequest;
import com.breezystall.platform.rbac.dto.req.GrantAllPermissionsRequest;
import com.breezystall.platform.rbac.dto.req.GrantPermissionRequest;
import com.breezystall.platform.rbac.dto.req.UpdateRolePermissionsRequest;
import com.breezystall.platform.rbac.entity.PlatformPermission;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.entity.PlatformRolePermission;
import com.breezystall.platform.rbac.repository.PlatformPermissionRepository;
import com.breezystall.platform.rbac.repository.PlatformRolePermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
    @Audit(
            action = "GRANT_ALL",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Grant all permissions to a platform role",
            entityId = "#request.roleId()"
    )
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
    @Audit(
            action = "GRANT",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Grant a permission to a platform role",
            entityId = "#request.roleId()"
    )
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
    @Audit(
            action = "REVOKE",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Revoke a permission from a platform role",
            entityId = "#roleId"
    )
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
    @Audit(
            action = "SYNC",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Sync permissions for a platform role",
            entityId = "#roleId"
    )
    public Set<String> syncPermissions(
            UUID roleId,
            UpdateRolePermissionsRequest request
    ) {

        PlatformRole role =
                roleService.findById(roleId);


        List<UUID> permissionIds =
                request.permissionIds() == null
                        ? List.of()
                        : request.permissionIds();


        Set<UUID> requestedIds =
                new LinkedHashSet<>(permissionIds);


        List<PlatformPermission> targetPermissions =
                permissionRepository.findAllById(requestedIds);


        if (targetPermissions.size() != requestedIds.size()) {
            throw new BadRequestException(
                    "One or more permission ids are invalid",
                    "INVALID_PERMISSION_IDS"
            );
        }


        Set<UUID> targetIdSet =
                targetPermissions.stream()
                        .map(PlatformPermission::getId)
                        .collect(Collectors.toSet());


        List<PlatformRolePermission> current =
                rolePermissionRepository.findByRoleId(roleId);


        for (PlatformRolePermission rolePermission : current) {

            if (!targetIdSet.contains(
                    rolePermission.getPermission().getId()
            )) {
                rolePermissionRepository.delete(rolePermission);
            }
        }


        Set<UUID> currentIdSet =
                current.stream()
                        .map(rp -> rp.getPermission().getId())
                        .collect(Collectors.toSet());


        for (PlatformPermission permission : targetPermissions) {

            if (currentIdSet.contains(permission.getId())) {
                continue;
            }


            save(
                    PlatformRolePermission.builder()
                            .role(role)
                            .permission(permission)
                            .build()
            );
        }


        return targetPermissions.stream()
                .map(permission ->
                        permission.getResource() + ":" + permission.getAction()
                )
                .collect(Collectors.toSet());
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