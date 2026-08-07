package com.supplychain.platform.tenant.entity;

import com.supplychain.common.infrastructure.persistence.entity.BaseEntity;
import com.supplychain.platform.tenant.enums.TenantStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "tenants",
        indexes = {
                @Index(name = "idx_tenant_slug", columnList = "slug")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Tenant extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TenantStatus status;

    @Column(nullable = false)
    private String contactEmail;

    private String contactPhone;

    @Column(nullable = false, unique = true)
    private String databaseName;
}