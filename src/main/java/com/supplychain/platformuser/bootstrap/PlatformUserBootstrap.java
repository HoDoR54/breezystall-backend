package com.supplychain.platformuser.bootstrap;

import com.supplychain.common.database.bootstrap.BootstrapTask;
import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformrbac.service.PlatformRoleService;
import com.supplychain.platformuser.dto.req.CreatePlatformUserRequest;
import com.supplychain.platformuser.dto.req.CreatePlatformUserRequest;
import com.supplychain.platformuser.service.PlatformUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(4)
@RequiredArgsConstructor
public class PlatformUserBootstrap implements BootstrapTask {

    private final PlatformUserService userService;
    private final PlatformRoleService roleService;
    private final PasswordEncoder passwordEncoder;


    @Value("${SUPER_ADMIN_EMAIL}")
    private String email;


    @Value("${SUPER_ADMIN_PASSWORD}")
    private String password;


    @Override
    public void execute() {

        if (userService.existsByEmail(email)) {
            return;
        }


        PlatformRole superAdmin =
                roleService.findByName("SUPER_ADMIN");


        userService.create(
                CreatePlatformUserRequest.builder()
                        .firstName("Super")
                        .lastName("Admin")
                        .email(email)
                        .passwordHash(password)
                        .role(superAdmin)
                        .build()
        );
    }
}