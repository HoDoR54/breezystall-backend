package com.breezystall.tenant.auth.dto.res;

/**
 * Enrollment material returned by {@code /two-factor/setup}. Only populated
 * for GOOGLE_AUTHENTICATOR — the EMAIL channel needs nothing from the client,
 * so both fields are null for it.
 */
public record TenantTwoFactorSetupResponse(

        String secret,

        String otpAuthUri
) {}
