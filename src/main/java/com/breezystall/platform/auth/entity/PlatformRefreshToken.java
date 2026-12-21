package com.breezystall.platform.auth.entity;

import com.breezystall.common.infrastructure.persistence.entity.BaseEntity;
import com.breezystall.platform.user.entity.PlatformUser;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "platform_refresh_tokens",
        indexes = {
                @Index(
                        name = "idx_refresh_token_hash",
                        columnList = "token_hash",
                        unique = true
                ),
                @Index(
                        name = "idx_refresh_token_user",
                        columnList = "user_id"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformRefreshToken extends BaseEntity {


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            nullable = false
    )
    private PlatformUser user;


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