package com.breezystall.tenant.auth.repository;

import com.breezystall.tenant.auth.entity.TenantRefreshToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TenantRefreshTokenRepository
        extends JpaRepository<TenantRefreshToken, UUID> {


    /**
     * Fetches user and role eagerly: refresh/logout run without a surrounding
     * transaction (the tenant context is set manually, like login), so lazy
     * proxies would have no session left to initialize.
     */
    @EntityGraph(attributePaths = {"user", "user.role"})
    Optional<TenantRefreshToken> findByTokenHash(
            String tokenHash
    );


    void deleteAllByUserId(UUID userId);


    @Modifying
    @Query("""
        DELETE FROM TenantRefreshToken t
        WHERE t.expiresAt < :now
           OR t.revokedAt IS NOT NULL
        """)
    void cleanup(Instant now);
}
