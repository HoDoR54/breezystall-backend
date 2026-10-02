package com.supplychain.tenant.provisioning;

import com.supplychain.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.supplychain.common.infrastructure.tenant.TenantContext;
import com.supplychain.common.infrastructure.tenant.TenantContextHolder;
import com.supplychain.platform.tenant.entity.Tenant;
import com.supplychain.tenant.user.entity.TenantUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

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

        TenantContext context =
                TenantContext.builder()
                        .tenantId(tenant.getId())
                        .slug(tenant.getSlug())
                        .databaseName(databaseName)
                        .build();

        TenantContextHolder.setContext(context);

        TenantUser rootUser;

        try {
            rootUser = tenantRootUserWriter.write(
                    tenant.getContactEmail(),
                    temporaryPassword
            );
        } finally {
            TenantContextHolder.clear();
        }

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


    private String generateTemporaryPassword() {

        byte[] bytes = new byte[TEMPORARY_PASSWORD_BYTES];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}
