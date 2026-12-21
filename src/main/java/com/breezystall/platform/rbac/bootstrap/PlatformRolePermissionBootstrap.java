package com.breezystall.platform.rbac.bootstrap;

import com.breezystall.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.breezystall.platform.rbac.dto.req.GrantAllPermissionsRequest;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.service.PlatformRolePermissionService;
import com.breezystall.platform.rbac.service.PlatformRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
@RequiredArgsConstructor
public class PlatformRolePermissionBootstrap implements BootstrapTask {

    private final PlatformRoleService roleService;
    private final PlatformRolePermissionService rolePermissionService;

    @Override
    public void execute() {

        PlatformRole superAdmin =
                roleService.findByName("SUPER_ADMIN");


        rolePermissionService.grantAllPermissions(
                GrantAllPermissionsRequest.builder()
                        .roleId(superAdmin.getId())
                        .build()
        );
    }
}