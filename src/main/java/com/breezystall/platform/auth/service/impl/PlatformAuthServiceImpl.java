package com.breezystall.platform.auth.service.impl;

import com.breezystall.common.infrastructure.audit.AuditContext;
import com.breezystall.common.infrastructure.audit.RequestMetadata;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.infrastructure.security.jwt.JwtService;
import com.breezystall.platform.audit.PlatformAuditRecorder;
import com.breezystall.platform.auth.dto.req.ChangePasswordRequest;
import com.breezystall.platform.auth.dto.req.LoginRequest;
import com.breezystall.platform.auth.dto.req.LogoutRequest;
import com.breezystall.platform.auth.dto.res.AuthenticatedUserResponse;
import com.breezystall.platform.auth.dto.res.LoginResponse;
import com.breezystall.platform.auth.entity.PlatformRefreshToken;
import com.breezystall.platform.auth.mapper.PlatformAuthMapper;
import com.breezystall.platform.auth.security.PlatformUserPrincipalMapper;
import com.breezystall.platform.auth.service.PlatformAuthService;
import com.breezystall.platform.auth.service.PlatformRefreshTokenService;
import com.breezystall.platform.rbac.service.PlatformRolePermissionService;
import com.breezystall.platform.user.entity.PlatformUser;
import com.breezystall.platform.user.service.PlatformUserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlatformAuthServiceImpl implements PlatformAuthService {

    private static final String AUTH_INVALID_CREDENTIALS = "AUTH_INVALID_CREDENTIALS";

    private final PlatformUserService platformUserService;
    private final PlatformRolePermissionService rolePermissionService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PlatformAuthMapper authMapper;
    private final PlatformRefreshTokenService platformRefreshTokenService;
    private final PlatformUserPrincipalMapper platformUserPrincipalMapper;
    private final PlatformAuditRecorder auditRecorder;

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {

        PlatformUser user =
                platformUserService.findByEmail(request.email());

        try {
            if (!passwordEncoder.matches(
                    request.password(),
                    user.getPasswordHash()
            )) {
                throw new UnauthorizedException(
                        "Invalid email or password",
                        AUTH_INVALID_CREDENTIALS
                );
            }

            if (!user.isEnabled()) {
                throw new UnauthorizedException(
                        "Account is disabled",
                        "AUTH_ACCOUNT_DISABLED"
                );
            }

            Set<String> permissions =
                    rolePermissionService.getPermissionKeys(
                            user.getRole().getId()
                    );

            UserPrincipal principal =
                    this.platformUserPrincipalMapper.map(
                            user,
                            permissions
                    );

            String accessToken =
                    jwtService.generateAccessToken(principal);

            String refreshToken =
                    jwtService.generateRefreshToken(principal);

            platformRefreshTokenService.save(
                    user,
                    refreshToken,
                    jwtService.getRefreshTokenExpirationSeconds()
            );

            recordLoginAudit(user.getId(), true, null);

            return LoginResponse.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .expiresIn(
                            jwtService.getAccessTokenExpirationSeconds()
                    )
                    .user(
                            authMapper.toAuthenticatedUser(
                                    user,
                                    permissions
                            )
                    )
                    .build();

        } catch (UnauthorizedException ex) {
            recordLoginAudit(user.getId(), false, ex.getMessage());
            throw ex;
        }
    }

    private void recordLoginAudit(UUID userId, boolean success, String failureMessage) {
        log.info(
                "recordLoginAudit() called: userId={}, success={}, failureMessage={}",
                userId,
                success,
                failureMessage
        );

        try {
            HttpServletRequest httpRequest = RequestMetadata.current();

            log.debug(
                    "Recording login audit: requestId={}, ip={}",
                    RequestMetadata.requestId(httpRequest),
                    RequestMetadata.ipAddress(httpRequest)
            );

            auditRecorder.record(new AuditContext(
                    RequestMetadata.requestId(httpRequest),
                    userId,
                    "LOGIN",
                    "AUTH",
                    null,
                    success ? "Platform user login" : "Platform user login — " + failureMessage,
                    success,
                    RequestMetadata.ipAddress(httpRequest),
                    RequestMetadata.userAgent(httpRequest),
                    null
            ));

            log.info("Login audit recorded successfully for user {}", userId);

        } catch (Exception e) {
            log.error("Failed to record login audit entry for user {}", userId, e);
        }
    }

    @Override
    @Transactional()
    public AuthenticatedUserResponse me(
            UserPrincipal principal
    ) {

        PlatformUser user =
                platformUserService.findById(
                        principal.getUserId()
                );


        return authMapper.toAuthenticatedUser(
                user,
                principal.getPermissions()
        );
    }

    @Override
    @Transactional
    public void changePassword(
            UserPrincipal principal,
            ChangePasswordRequest request
    ) {

        PlatformUser user =
                platformUserService.findById(
                        principal.getUserId()
                );

        if (!user.isEnabled()) {
            throw new UnauthorizedException(
                    "Account is disabled",
                    "AUTH_ACCOUNT_DISABLED"
            );
        }

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPasswordHash()
        )) {
            throw new UnauthorizedException(
                    "Current password is incorrect",
                    "AUTH_INVALID_CREDENTIALS"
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

        platformUserService.updatePassword(
                user.getId(),
                request.getNewPassword()
        );

        platformRefreshTokenService.revokeAllByUser(user);
    }

    @Override
    @Transactional
    public LoginResponse refresh(
            String rawRefreshToken
    ) {


        PlatformRefreshToken stored =
                platformRefreshTokenService.verify(
                        rawRefreshToken
                );


        PlatformUser user =
                stored.getUser();


        Set<String> permissions =
                rolePermissionService.getPermissionKeys(
                        user.getRole().getId()
                );


        UserPrincipal principal =
                this.platformUserPrincipalMapper.map(
                        user,
                        permissions
                );


        // revoke old token
        platformRefreshTokenService.revoke(
                stored
        );


        String newAccess =
                jwtService.generateAccessToken(
                        principal
                );


        String newRefresh =
                jwtService.generateRefreshToken(
                        principal
                );


        platformRefreshTokenService.save(
                user,
                newRefresh,
                jwtService.getRefreshTokenExpirationSeconds()
        );


        return LoginResponse.builder()
                .accessToken(newAccess)
                .refreshToken(newRefresh)
                .expiresIn(
                        jwtService.getAccessTokenExpirationSeconds()
                )
                .user(
                        authMapper.toAuthenticatedUser(
                                user,
                                permissions
                        )
                )
                .build();
    }

    @Override
    @Transactional
    public void logout(
            LogoutRequest request
    ) {

        PlatformRefreshToken refreshToken =
                platformRefreshTokenService.verify(
                        request.refreshToken()
                );


        platformRefreshTokenService.revoke(
                refreshToken
        );
    }
}