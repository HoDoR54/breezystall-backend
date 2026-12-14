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
 * Email-channel two-factor code for a tenant user, stored SHA-256 hashed.
 * Single-use and short-lived; verify attempts are capped by
 * {@code attemptCount}. Lives in the tenant database — no soft delete, rows
 * are consumed or removed by cleanup.
 */
@Entity
@Table(
        name = "tenant_two_factor_codes",
        indexes = {
                @Index(
                        name = "idx_tenant_two_factor_code_user",
                        columnList = "user_id"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantTwoFactorCode extends BaseEntity {


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            nullable = false
    )
    private TenantUser user;


    @Column(
            name = "code_hash",
            nullable = false,
            unique = true
    )
    private String codeHash;


    @Column(
            name = "expires_at",
            nullable = false
    )
    private Instant expiresAt;


    @Column(name = "used_at")
    private Instant usedAt;


    @Builder.Default
    @Column(name = "attempt_count", nullable = false)
    private int attemptCount = 0;


    public boolean isValid() {
        return usedAt == null &&
                Instant.now().isBefore(expiresAt) &&
                attemptCount < MAX_ATTEMPTS;
    }


    public void recordAttempt() {
        this.attemptCount++;
    }


    public void markUsed() {
        this.usedAt = Instant.now();
    }


    public static final int MAX_ATTEMPTS = 5;
}
