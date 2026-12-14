package com.supplychain.platform.user.bootstrap;

import com.supplychain.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.supplychain.platform.rbac.entity.PlatformRole;
import com.supplychain.platform.rbac.service.PlatformRoleService;
import com.supplychain.platform.user.dto.req.CreatePlatformUserRequest;
import com.supplychain.platform.user.service.PlatformUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(2)
@RequiredArgsConstructor
public class PlatformUserBootstrap implements BootstrapTask {

    private final PlatformUserService platformUserService;
    private final PlatformRoleService roleService;
    private final PasswordEncoder passwordEncoder;

    @Value("${SUPER_ADMIN_PASSWORD}")
    private String superAdminPassword;

    @Value("${SUPER_ADMIN_EMAIL:hponetaukyou@gmail.com}")
    private String superAdminEmail;


    @Override
    public void execute() {

        PlatformRole superAdmin =
                roleService.findByName("SUPER_ADMIN");


        if (!platformUserService.existsByEmail(superAdminEmail)) {

            platformUserService.create(
                    CreatePlatformUserRequest.builder()
                            .firstName("Super")
                            .lastName("Admin")
                            .email(superAdminEmail)
                            .passwordHash(
                                    passwordEncoder.encode(superAdminPassword)
                            )
                            .role(superAdmin)
                            .build()
            );
        }
    }
}