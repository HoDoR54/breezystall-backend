package com.scm.platform.rbac.bootstrap;

import com.scm.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.scm.platform.rbac.dto.req.GrantAllPermissionsRequest;
import com.scm.platform.rbac.entity.PlatformRole;
import com.scm.platform.rbac.service.PlatformRolePermissionService;
import com.scm.platform.rbac.service.PlatformRoleService;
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