package com.supplychain.platform.auth.repository;

import com.supplychain.platform.auth.entity.PlatformRefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlatformRefreshTokenRepository
        extends JpaRepository<PlatformRefreshToken, UUID> {


    Optional<PlatformRefreshToken> findByTokenHash(
            String tokenHash
    );


    void deleteAllByUserId(UUID userId);
}