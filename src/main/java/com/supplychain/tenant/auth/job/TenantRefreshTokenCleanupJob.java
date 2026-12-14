package com.supplychain.tenant.auth.job;

import com.supplychain.common.infrastructure.tenant.TenantContext;
import com.supplychain.common.infrastructure.tenant.TenantContextHolder;
import com.supplychain.platform.tenant.entity.Tenant;
import com.supplychain.platform.tenant.repository.TenantRepository;
import com.supplychain.tenant.auth.service.TenantRefreshTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Deletes expired/revoked refresh tokens in every tenant database. Tenant
 * tokens cannot share the platform cleanup job because they live in per-tenant
 * databases, so this iterates tenants and sets the context manually — the same
 * pattern {@code TenantAuthServiceImpl} uses for login.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TenantRefreshTokenCleanupJob {

    private final TenantRepository tenantRepository;
    private final TenantRefreshTokenService refreshTokenService;


    @Scheduled(cron = "0 30 3 * * *")
    public void cleanup() {

        List<Tenant> tenants = tenantRepository.findAll();

        for (Tenant tenant : tenants) {
            TenantContextHolder.setContext(
                    TenantContext.builder()
                            .tenantId(tenant.getId())
                            .slug(tenant.getSlug())
                            .databaseName(tenant.getDatabaseName())
                            .build()
            );
            try {
                refreshTokenService.cleanup();
            } catch (Exception ex) {
                // One broken tenant database must not stop the others.
                log.error(
                        "Failed to clean refresh tokens for tenant {} ({})",
                        tenant.getSlug(),
                        tenant.getDatabaseName(),
                        ex
                );
            } finally {
                TenantContextHolder.clear();
            }
        }
    }
}
