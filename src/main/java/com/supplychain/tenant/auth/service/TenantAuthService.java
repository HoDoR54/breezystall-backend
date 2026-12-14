package com.supplychain.tenant.auth.service;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.tenant.auth.dto.req.TenantLoginRequest;
import com.supplychain.tenant.auth.dto.req.TenantTokenRequest;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorRequestBody;
import com.supplychain.tenant.auth.dto.req.TenantTwoFactorVerifyRequest;
import com.supplychain.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.supplychain.tenant.auth.dto.res.TenantLoginResponse;

public interface TenantAuthService {

    TenantLoginResponse login(TenantLoginRequest request);

    /**
     * Login-challenge step: sends a verification code when the challenged
     * user's method is EMAIL. GOOGLE_AUTHENTICATOR is a no-op — the client
     * prompts for the app code directly.
     */
    void requestTwoFactorCode(TenantTwoFactorRequestBody request);

    /**
     * Login-challenge step: validates the pending two-factor token and code,
     * then issues the normal token pair.
     */
    TenantLoginResponse verifyTwoFactor(TenantTwoFactorVerifyRequest request);

    TenantLoginResponse refresh(TenantTokenRequest request);

    void logout(TenantTokenRequest request);

    TenantAuthenticatedUserResponse me(UserPrincipal principal);
}
