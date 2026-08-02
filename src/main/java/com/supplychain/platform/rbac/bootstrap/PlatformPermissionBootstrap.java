package com.supplychain.platform.rbac.bootstrap;

import com.supplychain.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.supplychain.platform.rbac.dto.req.CreatePlatformPermissionRequest;
import com.supplychain.platform.rbac.service.PlatformPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
@RequiredArgsConstructor
public class PlatformPermissionBootstrap implements BootstrapTask {

    private final PlatformPermissionService permissionService;


    @Override
    public void execute() {

        createPermission(
                "health",
                "check",
                "Allows checking application health."
        );

        createPermission(
                "platform_role",
                "create",
                "Allows creating platform roles."
        );

        createPermission(
                "platform_role",
                "read",
                "Allows viewing platform roles."
        );

        createPermission(
                "platform_role",
                "update",
                "Allows updating platform roles."
        );

        createPermission(
                "platform_role",
                "delete",
                "Allows deleting platform roles."
        );

        createPermission(
                "platform_role",
                "manage_permissions",
                "Allows granting and revoking permissions on a role."
        );

        createPermission(
                "platform_permission",
                "create",
                "Allows creating platform permissions."
        );

        createPermission(
                "platform_permission",
                "read",
                "Allows viewing platform permissions."
        );

        createPermission(
                "platform_permission",
                "update",
                "Allows updating platform permissions."
        );

        createPermission(
                "platform_permission",
                "delete",
                "Allows deleting platform permissions."
        );

        createPermission(
                "platform_audit",
                "read",
                "Allows viewing platform audit records."
        );
    }


    private void createPermission(
            String resource,
            String action,
            String description
    ) {

        if (permissionService.existsByResourceAndAction(resource, action)) {
            return;
        }


        permissionService.create(
                CreatePlatformPermissionRequest.builder()
                        .resource(resource)
                        .action(action)
                        .description(description)
                        .build()
        );
    }
}