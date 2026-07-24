package com.supplychain.rbac.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

import java.util.Set;
import java.util.HashSet;

@Entity
@Table(
        name = "permissions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"resource", "action"})
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission {

    private static final String SNAKE_CASE =
            "^[a-z][a-z0-9]*(?:_[a-z0-9]+)*$";

    @Id
    @GeneratedValue
    private UUID id;

    @NotBlank
    @Pattern(
            regexp = SNAKE_CASE,
            message = "Resource must be lower snake_case."
    )
    @Column(nullable = false, length = 100)
    private String resource;

    @NotBlank
    @Pattern(
            regexp = SNAKE_CASE,
            message = "Action must be lower snake_case."
    )
    @Column(nullable = false, length = 50)
    private String action;

    @Column(length = 255)
    private String description;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "permission", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<RolePermission> rolePermissions = new HashSet<>();

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    @Transient
    public String getPermission() {
        return resource + ":" + action;
    }
}