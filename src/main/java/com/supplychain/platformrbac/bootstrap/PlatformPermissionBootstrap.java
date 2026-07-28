package com.supplychain.platformrbac.bootstrap;

import com.supplychain.common.database.bootstrap.BootstrapTask;
import com.supplychain.platformrbac.entity.PlatformPermission;
import com.supplychain.platformrbac.service.PlatformPermissionService;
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
    }

    private void createPermission(
            String resource,
            String action,
            String description
    ) {
        if (permissionService.existsByResourceAndAction(resource, action)) {
            return;
        }

        permissionService.save(
                PlatformPermission.builder()
                        .resource(resource)
                        .action(action)
                        .description(description)
                        .build()
        );
    }
}