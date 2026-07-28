package com.supplychain.platformrbac.bootstrap;

import com.supplychain.common.database.bootstrap.BootstrapTask;
import com.supplychain.platformrbac.dto.req.GrantAllPermissionsRequest;
import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformrbac.service.PlatformRolePermissionService;
import com.supplychain.platformrbac.service.PlatformRoleService;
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