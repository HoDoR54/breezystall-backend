package com.breezystall.tenant.auth.service;

import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.common.infrastructure.security.token.TokenHashService;
import com.breezystall.tenant.auth.entity.TenantRefreshToken;
import com.breezystall.tenant.auth.repository.TenantRefreshTokenRepository;
import com.breezystall.tenant.user.entity.TenantUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Runs against whichever tenant database the current
 * {@code TenantContextHolder} routes to — callers must set the context first
 * (see {@code TenantAuthServiceImpl}).
 */
@Service
@RequiredArgsConstructor
public class TenantRefreshTokenService {

    private static final String INVALID_REFRESH_TOKEN =
            "AUTH_INVALID_REFRESH_TOKEN";


    private final TenantRefreshTokenRepository repository;
    private final TokenHashService hashService;


    @Transactional
    public void save(
            TenantUser user,
            String rawToken,
            long expirationSeconds
    ) {

        repository.save(
                TenantRefreshToken.builder()
                        .user(user)
                        .tokenHash(
                                hashService.hash(rawToken)
                        )
                        .expiresAt(
                                Instant.now()
                                        .plusSeconds(expirationSeconds)
                        )
                        .build()
        );
    }


    @Transactional(readOnly = true)
    public TenantRefreshToken verify(
            String rawToken
    ) {

        String tokenHash =
                hashService.hash(rawToken);


        TenantRefreshToken refreshToken =
                repository.findByTokenHash(tokenHash)
                        .orElseThrow(() ->
                                new UnauthorizedException(
                                        "Invalid refresh token",
                                        INVALID_REFRESH_TOKEN
                                )
                        );


        if (!refreshToken.isValid()) {
            throw new UnauthorizedException(
                    "Refresh token expired or revoked",
                    INVALID_REFRESH_TOKEN
            );
        }


        return refreshToken;
    }


    @Transactional
    public void revoke(
            TenantRefreshToken refreshToken
    ) {

        refreshToken.revoke();

        repository.save(refreshToken);
    }


    /** Revokes every stored refresh token for a user (e.g. after password reset). */
    @Transactional
    public void deleteAllForUser(java.util.UUID userId) {

        repository.deleteAllByUserId(userId);
    }


    @Transactional
    public void cleanup() {

        repository.cleanup(Instant.now());
    }
}
