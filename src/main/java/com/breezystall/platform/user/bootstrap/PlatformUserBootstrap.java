package com.breezystall.platform.user.bootstrap;

import com.breezystall.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.service.PlatformRoleService;
import com.breezystall.platform.user.dto.req.CreatePlatformUserRequest;
import com.breezystall.platform.user.service.PlatformUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
@RequiredArgsConstructor
public class PlatformUserBootstrap implements BootstrapTask {

    private final PlatformUserService platformUserService;
    private final PlatformRoleService roleService;

    @Value("${SUPER_ADMIN_PASSWORD}")
    private String superAdminPassword;

    @Value("${SUPER_ADMIN_EMAIL:hponetaukyou@gmail.com}")
    private String superAdminEmail;


    @Override
    public void execute() {

        PlatformRole superAdmin =
                roleService.findByName("SUPER_ADMIN");


        if (!platformUserService.existsByEmail(superAdminEmail)) {

            CreatePlatformUserRequest request =
                    new CreatePlatformUserRequest();
            request.setFirstName("Super");
            request.setLastName("Admin");
            request.setEmail(superAdminEmail);
            request.setPassword(superAdminPassword);
            request.setRoleId(superAdmin.getId());

            platformUserService.createSystemUser(request);
        }
    }
}