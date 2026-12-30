package com.breezystall.tenant.provisioning;

import com.breezystall.tenant.rbac.entity.TenantRole;
import com.breezystall.tenant.rbac.service.TenantRoleService;
import com.breezystall.tenant.user.entity.TenantUser;
import com.breezystall.tenant.user.repository.TenantUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes the first tenant user.
 *
 * <p>Kept apart from {@link TenantRootUserProvisioner} and given
 * {@link Propagation#REQUIRES_NEW} on purpose. This runs while the caller
 * still holds the master-database transaction opened by
 * {@code TenantServiceImpl.create}; joining it would bind the master
 * connection and write the root user into the master database instead of the
 * tenant's own.
 */
@Component
@RequiredArgsConstructor
public class TenantRootUserWriter {

    private final TenantRoleService tenantRoleService;
    private final TenantUserRepository tenantUserRepository;
    private final PasswordEncoder passwordEncoder;


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public TenantUser write(String email, String rawPassword) {

        // Admin-created tenants always start on a generated temporary
        // password, so the owner must replace it on first login.
        return write(
                "Root",
                "Administrator",
                email,
                rawPassword,
                true
        );
    }


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public TenantUser write(
            String firstName,
            String lastName,
            String email,
            String rawPassword,
            boolean mustChangePassword
    ) {

        TenantRole rootRole =
                tenantRoleService.findRootRole();

        TenantUser rootUser = TenantUser.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(rootRole)
                .enabled(true)
                .emailVerified(true)
                .mustChangePassword(mustChangePassword)
                .build();


        return tenantUserRepository.save(rootUser);
    }
}
