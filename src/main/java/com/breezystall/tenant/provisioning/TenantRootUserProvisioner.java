package com.breezystall.tenant.provisioning;

import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.breezystall.common.infrastructure.tenant.TenantContext;
import com.breezystall.common.infrastructure.tenant.TenantContextHolder;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.tenant.user.entity.TenantUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.function.Supplier;

/**
 * Brings a newly created tenant's database to life: creates it if needed,
 * applies {@code db/migration/tenant}, and inserts a {@code ROOT} user holding
 * every tenant scoped permission.
 *
 * <p>Runs on the request thread of tenant creation, so it manages the tenant
 * context itself rather than relying on {@code TenantFilter}. The context is
 * always cleared, because that thread returns to a pool.
 *
 * <p>The temporary password is logged and returned as a
 * {@link ProvisionedRootUser} so the caller can hand it over; it is not stored
 * anywhere in clear text.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TenantRootUserProvisioner {

    private static final int TEMPORARY_PASSWORD_BYTES = 18;

    private final TenantMigrationRunner tenantMigrationRunner;
    private final TenantRootUserWriter tenantRootUserWriter;

    private final SecureRandom secureRandom = new SecureRandom();


    /**
     * @return the created root user, including its temporary password
     */
    public ProvisionedRootUser provision(Tenant tenant) {

        String databaseName =
                tenant.getDatabaseName();

        tenantMigrationRunner.migrate(databaseName);

        String temporaryPassword =
                generateTemporaryPassword();

        TenantUser rootUser =
                inTenantContext(tenant, () ->
                        tenantRootUserWriter.write(
                                tenant.getContactEmail(),
                                temporaryPassword
                        )
                );

        log.warn(
                "Provisioned root user for tenant {} ({}) with temporary password: {} — "
                        + "record this now, it is not stored anywhere",
                tenant.getSlug(),
                tenant.getContactEmail(),
                temporaryPassword
        );

        return new ProvisionedRootUser(
                rootUser.getId(),
                rootUser.getEmail(),
                temporaryPassword
        );
    }


    /**
     * Self-service signup variant: same migrate + ROOT-role user, but with the
     * owner's real name and their own chosen password instead of a generated
     * temporary one. Returns the created user; no credentials to hand over.
     * {@code mustChangePassword} stays false for self-signup (the owner chose
     * the password) and is set when an admin-issued temporary password is used
     * (e.g. demo-request approval).
     */
    public TenantUser provisionOwner(
            Tenant tenant,
            String firstName,
            String lastName,
            String email,
            String password,
            boolean mustChangePassword
    ) {

        tenantMigrationRunner.migrate(tenant.getDatabaseName());

        return inTenantContext(tenant, () ->
                tenantRootUserWriter.write(
                        firstName,
                        lastName,
                        email,
                        password,
                        mustChangePassword
                )
        );
    }


    private <T> T inTenantContext(Tenant tenant, Supplier<T> action) {

        TenantContext context =
                TenantContext.builder()
                        .tenantId(tenant.getId())
                        .slug(tenant.getSlug())
                        .databaseName(tenant.getDatabaseName())
                        .build();

        TenantContextHolder.setContext(context);

        try {
            return action.get();
        } finally {
            TenantContextHolder.clear();
        }
    }


    private String generateTemporaryPassword() {

        byte[] bytes = new byte[TEMPORARY_PASSWORD_BYTES];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}
