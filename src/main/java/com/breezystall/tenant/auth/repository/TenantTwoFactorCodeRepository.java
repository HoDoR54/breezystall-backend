package com.breezystall.tenant.auth.repository;

import com.breezystall.tenant.auth.entity.TenantTwoFactorCode;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TenantTwoFactorCodeRepository
        extends JpaRepository<TenantTwoFactorCode, UUID> {


    /**
     * The newest unconsumed code for a user. Eagerly fetches the user because
     * verify can run without a surrounding transaction (tenant context set
     * manually, like login), so a lazy proxy would have no session.
     */
    @EntityGraph(attributePaths = "user")
    Optional<TenantTwoFactorCode> findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(
            UUID userId
    );


    /** Expires every unconsumed code for a user — called before issuing a new one. */
    @Modifying
    @Query("""
        UPDATE TenantTwoFactorCode c
        SET c.expiresAt = :now
        WHERE c.user.id = :userId
          AND c.usedAt IS NULL
        """)
    void expireAllUnusedForUser(@Param("userId") UUID userId, @Param("now") Instant now);


    @Modifying
    @Query("""
        DELETE FROM TenantTwoFactorCode c
        WHERE c.expiresAt < :now
           OR c.usedAt IS NOT NULL
        """)
    void cleanup(Instant now);
}
