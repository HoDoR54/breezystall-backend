package com.scm.platform.rbac.bootstrap;

import com.scm.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.scm.platform.rbac.definition.PlatformPermissionDefinitions;
import com.scm.platform.rbac.dto.req.CreatePlatformPermissionRequest;
import com.scm.platform.rbac.service.PlatformPermissionService;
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