package com.supplychain.platformrbac.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(
        name = "platform_permissions",
        uniqueConstraints = @UniqueConstraint(
                name = "uc_platform_permissions_resource_action",
                columnNames = {"resource", "action"}
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformPermission {

    private static final String SNAKE_CASE =
            "^[a-z][a-z0-9]*(?:_[a-z0-9]+)*$";

    @Id
    @GeneratedValue
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotBlank
    @Pattern(
            regexp = SNAKE_CASE,
            message = "Resource must be lower snake_case."
    )
    @Column(name = "resource", nullable = false, length = 100)
    private String resource;

    @NotBlank
    @Pattern(
            regexp = SNAKE_CASE,
            message = "Action must be lower snake_case."
    )
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "permission", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<PlatformRolePermission> rolePermissions = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    @Transient
    public String getPermission() {
        return resource + ":" + action;
    }
}