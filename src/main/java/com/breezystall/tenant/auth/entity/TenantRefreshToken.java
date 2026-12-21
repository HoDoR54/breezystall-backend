package com.breezystall.tenant.auth.entity;

import com.breezystall.common.infrastructure.persistence.entity.BaseEntity;
import com.breezystall.tenant.user.entity.TenantUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Stored (SHA-256 hashed) refresh token for a tenant user. Lives in the
 * tenant database, so it is only reachable while a tenant context is set.
 * No soft delete — rows are revoked or removed by the cleanup job.
 */
@Entity
@Table(
        name = "tenant_refresh_tokens",
        indexes = {
                @Index(
                        name = "idx_tenant_refresh_token_hash",
                        columnList = "token_hash",
                        unique = true
                ),
                @Index(
                        name = "idx_tenant_refresh_token_user",
                        columnList = "user_id"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantRefreshToken extends BaseEntity {


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            nullable = false
    )
    private TenantUser user;


    @Column(
            name = "token_hash",
            nullable = false,
            unique = true
    )
    private String tokenHash;


    @Column(
            name = "expires_at",
            nullable = false
    )
    private Instant expiresAt;


    @Builder.Default
    @Column(nullable = false)
    private boolean revoked = false;

    @Column(name = "revoked_at")
    private Instant revokedAt;


    public boolean isValid() {
        return !revoked &&
                Instant.now().isBefore(expiresAt);
    }


    public void revoke() {
        this.revoked = true;
        this.revokedAt = Instant.now();
    }
}
