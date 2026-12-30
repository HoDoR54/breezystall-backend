package com.breezystall.platform.user.entity;

import com.breezystall.common.infrastructure.persistence.entity.AuditableEntity;
import com.breezystall.platform.rbac.entity.PlatformRole;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "platform_users",
        uniqueConstraints = @UniqueConstraint(
                name = "uc_platform_users_email",
                columnNames = "email"
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformUser extends AuditableEntity {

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
    private PlatformRole role;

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

}