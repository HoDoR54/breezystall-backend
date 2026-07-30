package com.supplychain.platform.auth.service.impl;

import com.supplychain.common.exception.UnauthorizedException;
import com.supplychain.common.security.authentication.UserPrincipal;
import com.supplychain.common.security.jwt.JwtService;
import com.supplychain.platform.auth.dto.req.LoginRequest;
import com.supplychain.platform.auth.dto.res.AuthenticatedUserResponse;
import com.supplychain.platform.auth.dto.res.LoginResponse;
import com.supplychain.platform.auth.mapper.PlatformAuthMapper;
import com.supplychain.platform.auth.service.PlatformAuthService;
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
                UserPrincipal.from(
                        user,
                        permissions
                );

        String accessToken =
                jwtService.generateAccessToken(principal);

        String refreshToken =
                jwtService.generateRefreshToken(principal);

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
}