package com.supplychain.platform.rbac.bootstrap;

import com.supplychain.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.supplychain.platform.rbac.dto.req.GrantAllPermissionsRequest;
import com.supplychain.platform.rbac.entity.PlatformRole;
import com.supplychain.platform.rbac.service.PlatformRolePermissionService;
import com.supplychain.platform.rbac.service.PlatformRoleService;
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