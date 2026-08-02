package com.supplychain.platform.rbac.bootstrap;

import com.supplychain.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.supplychain.platform.rbac.dto.req.CreatePlatformRoleRequest;
import com.supplychain.platform.rbac.service.PlatformRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
public class PlatformRoleBootstrap implements BootstrapTask {

    private final PlatformRoleService roleService;


    @Override
    public void execute() {

        if (roleService.existsByName("SUPER_ADMIN")) {
            return;
        }


        roleService.create(
                CreatePlatformRoleRequest.builder()
                        .name("SUPER_ADMIN")
                        .description("Platform Super Administrator")
                        .system(true)
                        .active(true)
                        .build()
        );
    }
}