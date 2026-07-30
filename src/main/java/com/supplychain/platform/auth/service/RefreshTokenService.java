package com.supplychain.platform.auth.service;

import com.supplychain.common.security.token.TokenHashService;
import com.supplychain.platform.auth.entity.PlatformRefreshToken;
import com.supplychain.platform.auth.repository.PlatformRefreshTokenRepository;
import com.supplychain.platform.user.entity.PlatformUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.Instant;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class RefreshTokenService {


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



    @Transactional
    public PlatformRefreshToken verify(
            String rawToken
    ) {

        PlatformRefreshToken token =
                repository.findByTokenHash(
                                hashService.hash(rawToken)
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid refresh token"
                                )
                        );


        if (!token.isValid()) {
            throw new RuntimeException(
                    "Refresh token expired"
            );
        }


        return token;
    }



    @Transactional
    public void revoke(
            PlatformRefreshToken token
    ) {
        token.revoke();
        repository.save(token);
    }
}