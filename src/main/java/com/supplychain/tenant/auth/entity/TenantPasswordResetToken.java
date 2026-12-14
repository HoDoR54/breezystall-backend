package com.supplychain.tenant.auth.entity;

import com.supplychain.common.infrastructure.persistence.entity.BaseEntity;
import com.supplychain.tenant.user.entity.TenantUser;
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
 * Stored (SHA-256 hashed) password reset token for a tenant user. Lives in
 * the tenant database, so it is only reachable while a tenant context is
 * set. Single-use; issuing a new token invalidates previous unused ones.
 */
@Entity
@Table(
        name = "tenant_password_reset_tokens",
        indexes = {
                @Index(
                        name = "idx_tenant_password_reset_token_user",
                        columnList = "user_id"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantPasswordResetToken extends BaseEntity {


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


    @Column(name = "used_at")
    private Instant usedAt;


    public boolean isValid() {
        return usedAt == null &&
                Instant.now().isBefore(expiresAt);
    }


    public void markUsed() {
        this.usedAt = Instant.now();
    }
}
