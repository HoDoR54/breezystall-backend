package com.breezystall.platform.auth.repository;

import com.breezystall.platform.auth.entity.PlatformRefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PlatformRefreshTokenRepository
        extends JpaRepository<PlatformRefreshToken, UUID> {


    Optional<PlatformRefreshToken> findByTokenHash(
            String tokenHash
    );


    void deleteAllByUserId(UUID userId);

    @Modifying
    @Query("""
        DELETE FROM PlatformRefreshToken t
        WHERE t.expiresAt < :now
           OR t.revokedAt IS NOT NULL
        """)
    void cleanup(Instant now);
}