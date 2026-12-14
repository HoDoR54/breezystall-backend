package com.supplychain.tenant.auth.repository;

import com.supplychain.tenant.auth.entity.TenantPasswordResetToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TenantPasswordResetTokenRepository
        extends JpaRepository<TenantPasswordResetToken, UUID> {


    /**
     * Fetches the user eagerly: reset runs without a surrounding lazy session
     * beyond its own transaction, and the user is updated in the same tx.
     */
    @EntityGraph(attributePaths = "user")
    Optional<TenantPasswordResetToken> findByTokenHash(String tokenHash);


    /** Invalidates every unused token for a user — called before issuing a new one. */
    @Modifying
    @Query("""
        UPDATE TenantPasswordResetToken t
        SET t.usedAt = :now
        WHERE t.user.id = :userId
          AND t.usedAt IS NULL
        """)
    void invalidateAllUnusedForUser(@Param("userId") UUID userId, @Param("now") Instant now);


    @Modifying
    @Query("""
        DELETE FROM TenantPasswordResetToken t
        WHERE t.expiresAt < :now
           OR t.usedAt IS NOT NULL
        """)
    void cleanup(Instant now);
}
