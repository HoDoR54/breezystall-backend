package com.breezystall.tenant.user.entity;

import com.breezystall.common.infrastructure.persistence.entity.AuditableEntity;
import com.breezystall.tenant.rbac.entity.TenantRole;
import com.breezystall.tenant.user.enums.TwoFactorMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(
        name = "tenant_users",
        uniqueConstraints = @UniqueConstraint(
                name = "uc_tenant_users_email",
                columnNames = "email"
        )
)
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantUser extends AuditableEntity {

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private TenantRole role;

    @Builder.Default
    @Column(nullable = false)
    private boolean enabled = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean emailVerified = false;

    /**
     * True while the account still holds an admin-issued temporary password.
     * Cleared by any successful password change/reset; carried into the access
     * token so non-auth endpoints can be refused until then.
     */
    @Builder.Default
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword = false;

    @Builder.Default
    @Column(name = "deleted_at")
    private Instant deletedAt = null;

    /**
     * Opt-in two-factor state. {@code twoFactorMethod} and {@code totpSecret}
     * may be populated while {@code twoFactorEnabled} is still false — that is
     * the pending-enrollment state written by {@code /two-factor/setup}.
     */
    @Builder.Default
    @Column(name = "two_factor_enabled", nullable = false)
    private boolean twoFactorEnabled = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "two_factor_method", length = 30)
    private TwoFactorMethod twoFactorMethod;

    /**
     * Base32 TOTP secret for the GOOGLE_AUTHENTICATOR channel, written during
     * setup and cleared on disable. Stored alongside the credentials it
     * protects — encrypt at rest before production use.
     */
    @Column(name = "totp_secret", length = 64)
    private String totpSecret;

    public void softDelete() {
        this.deletedAt = Instant.now();
    }
}
