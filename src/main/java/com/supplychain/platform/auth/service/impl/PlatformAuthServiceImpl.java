package com.supplychain.platform.auth.service.impl;

import com.supplychain.common.shared.exception.UnauthorizedException;
import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.common.infrastructure.security.jwt.JwtService;
import com.supplychain.platform.auth.dto.req.LoginRequest;
import com.supplychain.platform.auth.dto.req.LogoutRequest;
import com.supplychain.platform.auth.dto.res.AuthenticatedUserResponse;
import com.supplychain.platform.auth.dto.res.LoginResponse;
import com.supplychain.platform.auth.entity.PlatformRefreshToken;
import com.supplychain.platform.auth.mapper.PlatformAuthMapper;
import com.supplychain.platform.auth.security.PlatformUserPrincipalMapper;
import com.supplychain.platform.auth.service.PlatformAuthService;
import com.supplychain.platform.auth.service.PlatformRefreshTokenService;
import com.supplychain.platform.rbac.service.PlatformRolePermissionService;
import com.supplychain.platform.user.entity.PlatformUser;
import com.supplychain.platform.user.service.PlatformUserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class PlatformAuthServiceImpl implements PlatformAuthService {

    private static final String AUTH_INVALID_CREDENTIALS = "AUTH_INVALID_CREDENTIALS";

    private final PlatformUserService platformUserService;
    private final PlatformRolePermissionService rolePermissionService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PlatformAuthMapper authMapper;
    private final PlatformRefreshTokenService platformRefreshTokenService;
    private final PlatformUserPrincipalMapper platformUserPrincipalMapper;

    @Override
    public LoginResponse login(LoginRequest request) {

        PlatformUser user =
                platformUserService.findByEmail(request.email());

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