package com.breezystall.tenant.user.enums;

/**
 * Second-factor channel a tenant user has enrolled in. Stored as a string on
 * {@code tenant_users.two_factor_method}.
 */
public enum TwoFactorMethod {

    EMAIL,

    GOOGLE_AUTHENTICATOR
}
