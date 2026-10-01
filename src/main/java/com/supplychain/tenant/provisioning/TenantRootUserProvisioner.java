package com.supplychain.tenant.provisioning;

import com.supplychain.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.supplychain.common.infrastructure.tenant.TenantContext;
import com.supplychain.common.infrastructure.tenant.TenantContextHolder;
import com.supplychain.platform.tenant.entity.Tenant;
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
 * <p>The temporary password is only logged. Callers that need to hand it to
 * someone should return it from the tenant creation response instead.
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
     * @return the generated temporary password for the root user
     */
    public String provision(Tenant tenant) {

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

        try {
            tenantRootUserWriter.write(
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

        return temporaryPassword;
    }


    private String generateTemporaryPassword() {

        byte[] bytes = new byte[TEMPORARY_PASSWORD_BYTES];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}
