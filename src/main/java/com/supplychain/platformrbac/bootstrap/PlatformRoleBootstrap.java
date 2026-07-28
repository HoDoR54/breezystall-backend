package com.supplychain.platformrbac.bootstrap;

import com.supplychain.common.database.bootstrap.BootstrapTask;
import com.supplychain.platformrbac.dto.req.CreatePlatformRoleRequest;
import com.supplychain.platformrbac.service.PlatformRoleService;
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