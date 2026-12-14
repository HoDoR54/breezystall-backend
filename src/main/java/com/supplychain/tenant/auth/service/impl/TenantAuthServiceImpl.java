package com.supplychain.tenant.auth.service.impl;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.common.infrastructure.security.jwt.JwtService;
import com.supplychain.common.infrastructure.tenant.TenantContext;
import com.supplychain.common.infrastructure.tenant.TenantContextHolder;
import com.supplychain.common.infrastructure.tenant.TenantLookupService;
import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.common.shared.exception.UnauthorizedException;
import com.supplychain.tenant.auth.dto.req.TenantLoginRequest;
import com.supplychain.tenant.auth.dto.req.TenantTokenRequest;
import com.supplychain.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.supplychain.tenant.auth.dto.res.TenantLoginResponse;
import com.supplychain.tenant.auth.entity.TenantRefreshToken;
import com.supplychain.tenant.auth.mapper.TenantAuthMapper;
import com.supplychain.tenant.auth.security.TenantUserPrincipalMapper;
import com.supplychain.tenant.auth.service.TenantAuthService;
import com.supplychain.tenant.auth.service.TenantRefreshTokenService;
import com.supplychain.tenant.rbac.service.TenantRolePermissionService;
import com.supplychain.tenant.user.entity.TenantUser;
import com.supplychain.tenant.user.service.TenantUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    private final TenantUserService tenantUserService;
    private final TenantRolePermissionService rolePermissionService;
    private final TenantLookupService tenantLookupService;
    private final TenantRefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TenantUserPrincipalMapper tenantUserPrincipalMapper;
    private final TenantAuthMapper tenantAuthMapper;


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

            return issueTokens(user, context.getTenantId());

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
