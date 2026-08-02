package com.supplychain.platform.rbac.entity;

import com.supplychain.common.infrastructure.persistence.entity.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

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
public class PlatformPermission extends BaseEntity {

    private static final String SNAKE_CASE =
            "^[a-z][a-z0-9]*(?:_[a-z0-9]+)*$";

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

    @OneToMany(mappedBy = "permission", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<PlatformRolePermission> rolePermissions = new HashSet<>();

    @Transient
    public String getPermission() {
        return resource + ":" + action;
    }

}