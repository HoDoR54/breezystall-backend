package com.supplychain.platform.rbac.bootstrap;

import com.supplychain.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.supplychain.platform.rbac.definition.PlatformPermissionDefinitions;
import com.supplychain.platform.rbac.dto.req.CreatePlatformPermissionRequest;
import com.supplychain.platform.rbac.service.PlatformPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(2)
@RequiredArgsConstructor
public class PlatformPermissionBootstrap implements BootstrapTask {

    private final PlatformPermissionService permissionService;

    @Override
    public void execute() {
        PlatformPermissionDefinitions.ALL
                .forEach(permissionService::createIfNotExists);
    }
}