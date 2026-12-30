package com.breezystall.tenant.auth.controller;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.tenant.auth.dto.req.TenantChangePasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantForgotPasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantLoginRequest;
import com.breezystall.tenant.auth.dto.req.TenantResetPasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantTokenRequest;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorDisableRequest;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorRequestBody;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorSetupRequest;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorVerifyRequest;
import com.breezystall.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.breezystall.tenant.auth.dto.res.TenantLoginResponse;
import com.breezystall.tenant.auth.dto.res.TenantTwoFactorSetupResponse;
import com.breezystall.tenant.auth.service.TenantAuthService;
import com.breezystall.tenant.auth.service.TenantTwoFactorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/tenant/auth")
@RequiredArgsConstructor
@Tag(
        name = "Tenant Auth",
        description = "Authenticate tenant users"
)
public class TenantAuthController {

    private final TenantAuthService tenantAuthService;
    private final TenantTwoFactorService tenantTwoFactorService;


    @Operation(
            summary = "tenant login",
            description = "exchanges tenant credentials for an access token scoped to the tenant."
    )
    @PostMapping("/login")
    public TenantLoginResponse login(
            @Valid @RequestBody TenantLoginRequest request
    ) {

        return tenantAuthService.login(request);
    }


    @Operation(
            summary = "refresh tenant token",
            description = "exchanges a stored refresh token for a new access/refresh token pair."
    )
    @PostMapping("/refresh")
    public TenantLoginResponse refresh(
            @Valid @RequestBody TenantTokenRequest request
    ) {

        return tenantAuthService.refresh(request);
    }


    @Operation(
            summary = "tenant logout",
            description = "revokes the given refresh token in the tenant database."
    )
    @PostMapping("/logout")
    public void logout(
            @Valid @RequestBody TenantTokenRequest request
    ) {

        tenantAuthService.logout(request);
    }


    @Operation(
            summary = "forgot password",
            description = "emails a password reset token/link. Always returns "
                    + "success — unknown or disabled accounts get the same response."
    )
    @PostMapping("/forgot-password")
    public void forgotPassword(
            @Valid @RequestBody TenantForgotPasswordRequest request
    ) {

        tenantAuthService.forgotPassword(request);
    }


    @Operation(
            summary = "reset password",
            description = "redeems a reset token: sets the new password and "
                    + "revokes all refresh tokens for the account."
    )
    @PostMapping("/reset-password")
    public void resetPassword(
            @Valid @RequestBody TenantResetPasswordRequest request
    ) {

        tenantAuthService.resetPassword(request);
    }


    @Operation(
            summary = "current tenant user",
            description = "returns the authenticated tenant user with its resolved permissions."
    )
    @GetMapping("/me")
    public TenantAuthenticatedUserResponse me(
            @AuthenticationPrincipal UserPrincipal principal
    ) {

        return tenantAuthService.me(principal);
    }


    @Operation(
            summary = "change password",
            description = "changes the authenticated user's password after "
                    + "re-confirming the current one, and revokes refresh tokens."
    )
    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TenantChangePasswordRequest request
    ) {

        tenantAuthService.changePassword(principal, request);
    }


    @Operation(
            summary = "two-factor setup",
            description = "starts enrollment for the given channel. "
                    + "GOOGLE_AUTHENTICATOR returns the secret and otpauth URI; "
                    + "EMAIL returns no content."
    )
    @PostMapping("/two-factor/setup")
    public ResponseEntity<TenantTwoFactorSetupResponse> twoFactorSetup(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TenantTwoFactorSetupRequest request
    ) {

        TenantTwoFactorSetupResponse response =
                tenantTwoFactorService.setup(principal, request);

        return response == null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(response);
    }


    @Operation(
            summary = "two-factor request code",
            description = "emails a verification code. Authenticated calls enroll; "
                    + "unauthenticated calls carry the slug and pending token from login."
    )
    @PostMapping("/two-factor/request")
    public void twoFactorRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) TenantTwoFactorRequestBody request
    ) {

        if (principal != null) {
            tenantTwoFactorService.requestCode(principal);
            return;
        }

        tenantAuthService.requestTwoFactorCode(
                request == null ? new TenantTwoFactorRequestBody() : request
        );
    }


    @Operation(
            summary = "two-factor verify",
            description = "confirms a pending enrollment, or completes the "
                    + "unauthenticated login challenge and returns a token pair."
    )
    @PostMapping("/two-factor/verify")
    public ResponseEntity<?> twoFactorVerify(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TenantTwoFactorVerifyRequest request
    ) {

        if (principal != null) {
            tenantTwoFactorService.verify(principal, request);
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(
                tenantAuthService.verifyTwoFactor(request)
        );
    }


    @Operation(
            summary = "two-factor disable",
            description = "removes the second factor after password re-confirmation."
    )
    @PostMapping("/two-factor/disable")
    public void twoFactorDisable(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TenantTwoFactorDisableRequest request
    ) {

        tenantTwoFactorService.disable(principal, request);
    }
}
