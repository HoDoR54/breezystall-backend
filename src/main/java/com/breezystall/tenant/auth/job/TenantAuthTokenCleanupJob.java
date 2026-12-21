package com.breezystall.tenant.auth.job;

import com.breezystall.common.infrastructure.tenant.TenantContext;
import com.breezystall.common.infrastructure.tenant.TenantContextHolder;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.repository.TenantRepository;
import com.breezystall.tenant.auth.service.TenantPasswordResetService;
import com.breezystall.tenant.auth.service.TenantRefreshTokenService;
import com.breezystall.tenant.auth.service.TenantTwoFactorCodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Deletes expired/used auth artifacts in every tenant database: refresh
 * tokens, two-factor codes, and password reset tokens. Tenant data cannot
 * share the platform cleanup job because it lives in per-tenant databases,
 * so this iterates tenants and sets the context manually — the same pattern
 * {@code TenantAuthServiceImpl} uses for login.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TenantAuthTokenCleanupJob {

    private final TenantRepository tenantRepository;
    private final TenantRefreshTokenService refreshTokenService;
    private final TenantTwoFactorCodeService twoFactorCodeService;
    private final TenantPasswordResetService passwordResetService;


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
                twoFactorCodeService.cleanup();
                passwordResetService.cleanup();
            } catch (Exception ex) {
                // One broken tenant database must not stop the others.
                log.error(
                        "Failed to clean auth tokens for tenant {} ({})",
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
