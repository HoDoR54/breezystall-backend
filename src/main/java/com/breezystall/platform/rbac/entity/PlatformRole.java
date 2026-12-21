package com.breezystall.platform.rbac.entity;

import com.breezystall.common.infrastructure.persistence.entity.BaseEntity;
import com.breezystall.platform.user.entity.PlatformUser;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "platform_roles",
        uniqueConstraints = @UniqueConstraint(
                name = "uc_platform_roles_name",
                columnNames = "name"
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformRole extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    @Builder.Default
    private boolean system = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @OneToMany(mappedBy = "role", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<PlatformUser> users = new HashSet<>();

    @OneToMany(mappedBy = "role", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<PlatformRolePermission> rolePermissions = new HashSet<>();

}