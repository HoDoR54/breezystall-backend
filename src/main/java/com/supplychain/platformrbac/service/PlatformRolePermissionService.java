package com.supplychain.platformrbac.service;

import com.supplychain.platformrbac.entity.PlatformPermission;
import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformrbac.entity.PlatformRolePermission;
import com.supplychain.platformrbac.repository.PlatformPermissionRepository;
import com.supplychain.platformrbac.repository.PlatformRolePermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlatformRolePermissionService {

    private final PlatformPermissionRepository permissionRepository;
    private final PlatformRolePermissionRepository rolePermissionRepository;

    public PlatformRolePermission save(
            PlatformRolePermission rolePermission
    ) {
        return rolePermissionRepository.save(rolePermission);
    }

    public boolean exists(
            PlatformRole role,
            PlatformPermission permission
    ) {
        return rolePermissionRepository.existsByRoleAndPermission(role, permission);
    }

    @Transactional
    public void grantAllPermissions(PlatformRole role) {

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
            PlatformRole role,
            PlatformPermission permission
    ) {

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
}