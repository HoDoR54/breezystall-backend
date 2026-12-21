package com.breezystall.tenant.auth.service;

import com.breezystall.tenant.auth.entity.TenantTwoFactorCode;
import com.breezystall.tenant.user.entity.TenantUser;

/**
 * Issues and verifies email-channel two-factor codes inside a tenant
 * database. Codes are 6 digits from {@link java.security.SecureRandom},
 * stored SHA-256 hashed, valid for 10 minutes, single-use, and capped at
 * {@link TenantTwoFactorCode#MAX_ATTEMPTS} verify attempts.
 *
 * <p>Callers must have {@code TenantContextHolder} set first — same contract
 * as {@link TenantRefreshTokenService}.
 */
public interface TenantTwoFactorCodeService {

    /**
     * Generates a fresh code for the user, invalidating any previous
     * unconsumed codes, and returns the raw code for delivery. The raw value
     * is never stored.
     */
    String createForUser(TenantUser user);

    /**
     * Checks {@code rawCode} against the user's newest unconsumed code.
     * Records the attempt either way; throws when no usable code exists.
     *
     * @throws com.breezystall.common.shared.exception.UnauthorizedException
     *         on unknown/expired/exhausted code or wrong value
     */
    void verify(TenantUser user, String rawCode);

    void cleanup();
}
