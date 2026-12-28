package com.breezystall.platform.tenant.dto.res;

import com.breezystall.tenant.auth.dto.res.TenantLoginResponse;

/**
 * Result of self-service signup: the provisioned tenant's slug plus an
 * already-authenticated session, so the client can sign the owner in
 * immediately without a second login call.
 */
public record TenantSignupResponse(

        String tenantSlug,

        TenantLoginResponse session

) {}
