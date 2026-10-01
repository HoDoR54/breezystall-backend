package com.supplychain.tenant.rbac.entity;

import com.supplychain.common.infrastructure.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
        name = "tenant_permissions",
        uniqueConstraints = @UniqueConstraint(
                name = "uc_tenant_permissions_resource_action",
                columnNames = {"resource", "action"}
        )
)
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantPermission extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String resource;

    @Column(nullable = false, length = 50)
    private String action;

    @Column(length = 255)
    private String description;

    @Builder.Default
    @Column(name = "deleted_at")
    private Instant deletedAt = null;

    public String key() {
        return resource + ":" + action;
    }
}
