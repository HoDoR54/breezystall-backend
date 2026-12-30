package com.breezystall.tenant.auth.service.impl;

import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.infrastructure.security.jwt.JwtService;
import com.breezystall.common.infrastructure.security.totp.TotpService;
import com.breezystall.common.infrastructure.tenant.TenantContext;
import com.breezystall.common.infrastructure.tenant.TenantContextHolder;
import com.breezystall.common.infrastructure.tenant.TenantLookupService;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.tenant.auth.dto.req.TenantChangePasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantForgotPasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantLoginRequest;
import com.breezystall.tenant.auth.dto.req.TenantResetPasswordRequest;
import com.breezystall.tenant.auth.dto.req.TenantTokenRequest;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorRequestBody;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorVerifyRequest;
import com.breezystall.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.breezystall.tenant.auth.dto.res.TenantLoginResponse;
import com.breezystall.tenant.auth.entity.TenantRefreshToken;
import com.breezystall.tenant.auth.mapper.TenantAuthMapper;
import com.breezystall.tenant.auth.security.TenantUserPrincipalMapper;
import com.breezystall.tenant.auth.service.TenantAuthService;
import com.breezystall.tenant.auth.service.TenantPasswordResetService;
import com.breezystall.tenant.auth.service.TenantRefreshTokenService;
import com.breezystall.tenant.auth.service.TenantTwoFactorCodeService;
import com.breezystall.tenant.rbac.service.TenantRolePermissionService;
import com.breezystall.tenant.user.entity.TenantUser;
import com.breezystall.tenant.user.enums.TwoFactorMethod;
import com.breezystall.tenant.user.service.TenantUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;

/**
 * Tenant login is deliberately not wrapped in a single transaction. The first
 * statement has to read the master database to turn a slug into a database
 * name, and a transaction opened before the tenant context exists would bind
 * the master connection and keep using it for the credential check. Each
 * repository call therefore gets its own transaction, resolved against the
 * tenant pool once the context is set.
 */
@Service
@RequiredArgsConstructor
public class TenantAuthServiceImpl implements TenantAuthService {

    private static final String USER_NOT_FOUND = "TENANT_USER_NOT_FOUND";

    private static final String INVALID_CREDENTIALS = "AUTH_INVALID_CREDENTIALS";

    private static final String ACCOUNT_DISABLED = "AUTH_ACCOUNT_DISABLED";

    private static final String INVALID_CURRENT_PASSWORD =
            "AUTH_INVALID_CURRENT_PASSWORD";

    private final TenantUserService tenantUserService;
    private final TenantRolePermissionService rolePermissionService;
    private final TenantLookupService tenantLookupService;
    private final TenantRefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TenantUserPrincipalMapper tenantUserPrincipalMapper;
    private final TenantAuthMapper tenantAuthMapper;
    private final TenantTwoFactorCodeService twoFactorCodeService;
    private final TotpService totpService;
    private final EmailService emailService;
    private final TenantPasswordResetService passwordResetService;

    /**
     * Public web-app URL used to build the reset link in emails. Empty in
     * dev — the email then carries the raw token instead of a link.
     */
    @Value("${APP_FRONTEND_URL:}")
    private String frontendUrl;


    @Override
    public TenantLoginResponse login(TenantLoginRequest request) {

        // No tenant context yet, so this resolves against the master database.
        TenantContext context =
                tenantLookupService.resolveActiveTenantBySlug(
                        request.getTenantSlug()
                );

        TenantContextHolder.setContext(context);

        try {
            TenantUser user =
                    tenantUserService.findByEmail(request.getEmail())
                            .orElseThrow(() ->
                                    new UnauthorizedException(
                                            "Invalid email or password",
                                            INVALID_CREDENTIALS
                                    )
                            );

            if (!passwordEncoder.matches(
                    request.getPassword(),
                    user.getPasswordHash()
            )) {
                throw new UnauthorizedException(
                        "Invalid email or password",
                        INVALID_CREDENTIALS
                );
            }

            if (!user.isEnabled()) {
                throw new UnauthorizedException(
                        "Account is disabled",
                        ACCOUNT_DISABLED
                );
            }

            // Correct password but a second factor is enrolled: hand back a
            // short-lived two-factor token instead of real credentials.
            if (user.isTwoFactorEnabled()) {
                return TenantLoginResponse.builder()
                        .requiresTwoFactor(true)
                        .twoFactorToken(
                                jwtService.generateTwoFactorToken(
                                        user.getId(),
                                        context.getTenantId()
                                )
                        )
                        .build();
            }

            return issueTokens(user, context.getTenantId());

        } finally {
            TenantContextHolder.clear();
        }
    }


    /**
     * Login-challenge step 1: resolves the pending two-factor token, then —
     * for the EMAIL channel — generates a code and emails it. Same
     * no-single-transaction constraint as login.
     */
    @Override
    public void requestTwoFactorCode(TenantTwoFactorRequestBody request) {

        TenantContext context = resolveChallengeContext(request);

        try {
            TenantUser user = findChallengedUser(request);

            if (user.getTwoFactorMethod() != TwoFactorMethod.EMAIL) {
                // GOOGLE_AUTHENTICATOR needs no server round-trip — the
                // client prompts for the app code directly.
                return;
            }

            String code = twoFactorCodeService.createForUser(user);

            emailService.sendEmail(
                    user.getEmail(),
                    "Your verification code",
                    "Your two-factor verification code is: " + code
                            + "\n\nIt expires in 10 minutes. If you did not request it, ignore this email."
            );
        } finally {
            TenantContextHolder.clear();
        }
    }


    /**
     * Login-challenge step 2: validates the pending token and the code for
     * the user's enrolled channel, then issues the normal token pair.
     */
    @Override
    public TenantLoginResponse verifyTwoFactor(TenantTwoFactorVerifyRequest request) {

        TenantContext context = resolveChallengeContext(request);

        try {
            TenantUser user = findChallengedUser(request);

            if (!user.isTwoFactorEnabled() || user.getTwoFactorMethod() == null) {
                throw new UnauthorizedException(
                        "Two-factor authentication is not enabled for this account",
                        INVALID_CREDENTIALS
                );
            }

            boolean valid = switch (user.getTwoFactorMethod()) {
                case EMAIL -> {
                    // Throws UnauthorizedException on any failure.
                    twoFactorCodeService.verify(user, request.getCode());
                    yield true;
                }
                case GOOGLE_AUTHENTICATOR ->
                        totpService.verify(user.getTotpSecret(), request.getCode());
            };

            if (!valid) {
                throw new UnauthorizedException(
                        "Invalid verification code",
                        "AUTH_INVALID_TWO_FACTOR_CODE"
                );
            }

            return issueTokens(user, context.getTenantId());
        } finally {
            TenantContextHolder.clear();
        }
    }


    /**
     * Shared routing for the unauthenticated challenge endpoints: slug →
     * tenant context, held for the duration of the caller's try block.
     * Rejects requests missing either field before any lookup runs.
     */
    private TenantContext resolveChallengeContext(
            TenantTwoFactorRequestBody request
    ) {

        if (request.getTenantSlug() == null || request.getTenantSlug().isBlank()
                || request.getTwoFactorToken() == null || request.getTwoFactorToken().isBlank()) {
            throw new UnauthorizedException(
                    "Tenant slug and two-factor token are required",
                    INVALID_CREDENTIALS
            );
        }

        TenantContext context =
                tenantLookupService.resolveActiveTenantBySlug(
                        request.getTenantSlug()
                );

        TenantContextHolder.setContext(context);

        return context;
    }


    /**
     * Extracts the user id from the pending two-factor token and loads the
     * user with their role — the same eager fetch login needs, since
     * {@code issueTokens} maps outside a transaction.
     */
    private TenantUser findChallengedUser(TenantTwoFactorRequestBody request) {

        UUID userId;

        try {
            userId = UUID.fromString(
                    jwtService.extractTwoFactorClaims(
                            request.getTwoFactorToken()
                    ).getSubject()
            );
        } catch (Exception e) {
            throw new UnauthorizedException(
                    "Invalid two-factor token",
                    INVALID_CREDENTIALS
            );
        }

        return tenantUserService.findByIdWithRole(userId)
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Invalid two-factor token",
                                INVALID_CREDENTIALS
                        )
                );
    }


    /**
     * Emails a reset token when the account exists and is enabled; silently
     * does nothing otherwise so the endpoint cannot enumerate users. Same
     * no-single-transaction constraint as login.
     */
    @Override
    public void forgotPassword(TenantForgotPasswordRequest request) {

        TenantContext context =
                tenantLookupService.resolveActiveTenantBySlug(
                        request.getTenantSlug()
                );

        TenantContextHolder.setContext(context);

        try {
            tenantUserService.findByEmail(request.getEmail())
                    .filter(TenantUser::isEnabled)
                    .ifPresent(user -> {
                        String token = passwordResetService.createForUser(user);

                        String body = frontendUrl == null || frontendUrl.isBlank()
                                ? "Your password reset token is: " + token
                                        + "\n\nIt expires in 30 minutes. If you did not request it, ignore this email."
                                : "Reset your password: " + frontendUrl
                                        + "/reset-password?tenantSlug="
                                        + URLEncoder.encode(
                                                request.getTenantSlug(),
                                                StandardCharsets.UTF_8
                                        )
                                        + "&token="
                                        + URLEncoder.encode(
                                                token,
                                                StandardCharsets.UTF_8
                                        )
                                        + "\n\nThe link expires in 30 minutes. If you did not request it, ignore this email.";

                        emailService.sendEmail(
                                user.getEmail(),
                                "Password reset",
                                body
                        );
                    });
        } finally {
            TenantContextHolder.clear();
        }
    }


    /**
     * Redeems a reset token inside the tenant database. The heavy lifting —
     * password update, token consumption, refresh-token revocation — is one
     * transaction in {@link TenantPasswordResetService#resetPassword}.
     */
    @Override
    public void resetPassword(TenantResetPasswordRequest request) {

        TenantContext context =
                tenantLookupService.resolveActiveTenantBySlug(
                        request.getTenantSlug()
                );

        TenantContextHolder.setContext(context);

        try {
            passwordResetService.resetPassword(
                    request.getToken(),
                    request.getNewPassword()
            );
        } finally {
            TenantContextHolder.clear();
        }
    }


    /**
     * Exchanges a stored refresh token for a new token pair. Like login, this
     * cannot be one transaction: the tenant context only exists after the
     * slug lookup, so each repository call resolves its own transaction
     * against the tenant pool.
     */
    @Override
    public TenantLoginResponse refresh(TenantTokenRequest request) {

        TenantContext context =
                tenantLookupService.resolveActiveTenantBySlug(
                        request.getTenantSlug()
                );

        TenantContextHolder.setContext(context);

        try {
            TenantRefreshToken stored =
                    refreshTokenService.verify(request.getRefreshToken());

            TenantUser user = stored.getUser();

            refreshTokenService.revoke(stored);

            return issueTokens(user, context.getTenantId());

        } finally {
            TenantContextHolder.clear();
        }
    }


    @Override
    public void logout(TenantTokenRequest request) {

        TenantContext context =
                tenantLookupService.resolveActiveTenantBySlug(
                        request.getTenantSlug()
                );

        TenantContextHolder.setContext(context);

        try {
            refreshTokenService.revoke(
                    refreshTokenService.verify(request.getRefreshToken())
            );
        } finally {
            TenantContextHolder.clear();
        }
    }


    /**
     * Self-service password change for the authenticated tenant user. Runs
     * inside the tenant context resolved from the JWT; revokes refresh tokens
     * afterwards so other sessions cannot keep rotating credentials.
     */
    @Override
    @Transactional
    public void changePassword(
            UserPrincipal principal,
            TenantChangePasswordRequest request
    ) {

        TenantContext context =
                TenantContextHolder.getContext();

        if (context == null) {
            throw new UnauthorizedException(
                    "No tenant context on request",
                    INVALID_CREDENTIALS
            );
        }

        TenantUser user =
                tenantUserService.findById(principal.getUserId())
                        .orElseThrow(() ->
                                ResourceNotFoundException.of(
                                        "TenantUser",
                                        principal.getUserId(),
                                        USER_NOT_FOUND
                                )
                        );

        if (!user.isEnabled()) {
            throw new UnauthorizedException(
                    "Account is disabled",
                    ACCOUNT_DISABLED
            );
        }

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPasswordHash()
        )) {
            throw new UnauthorizedException(
                    "Current password is incorrect",
                    INVALID_CURRENT_PASSWORD
            );
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPasswordHash()
        )) {
            throw new BusinessException(
                    "New password must be different from the current password",
                    "AUTH_PASSWORD_UNCHANGED"
            );
        }

        tenantUserService.updatePassword(
                user.getId(),
                request.getNewPassword()
        );

        refreshTokenService.deleteAllForUser(user.getId());
    }


    @Override
    @Transactional(readOnly = true)
    public TenantAuthenticatedUserResponse me(UserPrincipal principal) {

        TenantContext context =
                TenantContextHolder.getContext();

        if (context == null) {
            throw new UnauthorizedException(
                    "No tenant context on request",
                    INVALID_CREDENTIALS
            );
        }

        TenantUser user =
                tenantUserService.findById(
                                principal.getUserId()
                        )
                        .orElseThrow(() ->
                                ResourceNotFoundException.of(
                                        "TenantUser",
                                        principal.getUserId(),
                                        USER_NOT_FOUND
                                )
                        );

        Set<String> permissions =
                rolePermissionService.getPermissionKeys(
                        user.getRole().getId()
                );

        return tenantAuthMapper.toAuthenticatedUser(
                user,
                context.getTenantId(),
                permissions
        );
    }


    private TenantLoginResponse issueTokens(
            TenantUser user,
            UUID tenantId
    ) {

        Set<String> permissions =
                rolePermissionService.getPermissionKeys(
                        user.getRole().getId()
                );

        UserPrincipal principal =
                tenantUserPrincipalMapper.map(
                        user,
                        tenantId,
                        permissions
                );

        String accessToken =
                jwtService.generateAccessToken(principal);

        String refreshToken =
                jwtService.generateRefreshToken(principal);

        // Persisted (hashed) in the tenant database so /refresh and /logout
        // can verify it later — previously the returned token was unusable.
        refreshTokenService.save(
                user,
                refreshToken,
                jwtService.getRefreshTokenExpirationSeconds()
        );

        return TenantLoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtService.getAccessTokenExpirationSeconds())
                .user(
                        tenantAuthMapper.toAuthenticatedUser(
                                user,
                                tenantId,
                                permissions
                        )
                )
                .build();
    }
}
