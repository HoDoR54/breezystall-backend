package com.breezystall.platform.tenant.service;

import com.breezystall.platform.tenant.dto.req.TenantSignupRequest;

/**
 * Self-service tenant provisioning for the public signup endpoint. Keeps the
 * transactional boundary separate from {@link TenantSignupService}: the
 * master-database transaction must commit before the follow-up login runs,
 * because login manages {@code TenantContextHolder} itself and cannot join a
 * transaction that already holds the master connection.
 */
public interface TenantSignupProvisioner {

    /**
     * Creates the tenant row, its database, migrations, and the owner's ROOT
     * user with the requested credentials.
     *
     * @param mustChangePassword true when {@code request.getPassword()} is an
     *                           admin-issued temporary password (demo-request
     *                           approval); false when the owner chose it
     *                           themselves (self-service signup)
     * @return the tenant slug that was assigned
     */
    String provision(TenantSignupRequest request, boolean mustChangePassword);
}
