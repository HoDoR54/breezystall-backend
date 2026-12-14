package com.supplychain.tenant.auth.service;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorDisableRequest;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorSetupRequest;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorVerifyRequest;
import com.supplychain.tenant.auth.dto.res.TenantTwoFactorSetupResponse;

/**
 * Authenticated two-factor enrollment and management. Runs inside the
 * request's transaction — the tenant context is already set by the filter.
 */
public interface TenantTwoFactorService {

    /**
     * Starts enrollment for the given channel. GOOGLE_AUTHENTICATOR returns
     * the secret + otpauth URI; EMAIL needs nothing and yields null (the
     * caller responds 204).
     */
    TenantTwoFactorSetupResponse setup(
            UserPrincipal principal,
            TenantTwoFactorSetupRequest request
    );

    /**
     * Emails a fresh verification code. Only meaningful for the EMAIL
     * channel — GOOGLE_AUTHENTICATOR has no request step.
     */
    void requestCode(UserPrincipal principal);

    /** Confirms pending enrollment; activates the second factor. */
    void verify(
            UserPrincipal principal,
            TenantTwoFactorVerifyRequest request
    );

    /** Removes the second factor after password re-confirmation. */
    void disable(
            UserPrincipal principal,
            TenantTwoFactorDisableRequest request
    );
}
