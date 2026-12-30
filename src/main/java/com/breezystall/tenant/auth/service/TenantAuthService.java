package com.breezystall.tenant.auth.service;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.tenant.auth.dto.req.TenantChangePasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantForgotPasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantLoginRequest;
import com.breezystall.tenant.auth.dto.req.TenantResetPasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantTokenRequest;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorRequestBody;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorVerifyRequest;
import com.breezystall.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.breezystall.tenant.auth.dto.res.TenantLoginResponse;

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

    /**
     * Emails a password reset link/token. Always succeeds silently — unknown
     * or disabled users get the same response so the endpoint cannot be used
     * to enumerate accounts.
     */
    void forgotPassword(TenantForgotPasswordRequest request);

    /** Redeems a reset token: sets the new password and revokes refresh tokens. */
    void resetPassword(TenantResetPasswordRequest request);

    TenantLoginResponse refresh(TenantTokenRequest request);

    void logout(TenantTokenRequest request);

    /**
     * Self-service password change for the authenticated tenant user. Verifies
     * the current password, then revokes all refresh tokens so existing
     * sessions must re-authenticate.
     */
    void changePassword(
            UserPrincipal principal,
            TenantChangePasswordRequest request
    );

    TenantAuthenticatedUserResponse me(UserPrincipal principal);
}
