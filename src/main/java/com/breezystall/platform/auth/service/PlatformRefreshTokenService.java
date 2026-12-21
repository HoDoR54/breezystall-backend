package com.breezystall.platform.auth.service;

import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.common.infrastructure.security.token.TokenHashService;
import com.breezystall.platform.auth.entity.PlatformRefreshToken;
import com.breezystall.platform.auth.repository.PlatformRefreshTokenRepository;
import com.breezystall.platform.user.entity.PlatformUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PlatformRefreshTokenService {

    private static final String INVALID_REFRESH_TOKEN =
            "AUTH_INVALID_REFRESH_TOKEN";


    private final PlatformRefreshTokenRepository repository;
    private final TokenHashService hashService;


    @Transactional
    public void save(
            PlatformUser user,
            String rawToken,
            long expirationSeconds
    ) {

        repository.save(
                PlatformRefreshToken.builder()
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
    public PlatformRefreshToken verify(
            String rawToken
    ) {

        String tokenHash =
                hashService.hash(rawToken);


        PlatformRefreshToken refreshToken =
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
            PlatformRefreshToken refreshToken
    ) {

        refreshToken.revoke();

        repository.save(refreshToken);
    }


    @Transactional
    public void revokeAllByUser(
            PlatformUser user
    ) {

        repository.deleteAllByUserId(
                user.getId()
        );
    }


    @Transactional
    public void delete(
            PlatformRefreshToken refreshToken
    ) {

        repository.delete(refreshToken);
    }

    @Transactional
    public void cleanup() {

        repository.cleanup(Instant.now());
    }
}