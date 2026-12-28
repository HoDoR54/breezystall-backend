package com.breezystall.platform.demo.entity;

import com.breezystall.common.infrastructure.persistence.entity.BaseEntity;
import com.breezystall.platform.demo.enums.DemoRequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "demo_requests",
        indexes = {
                @Index(name = "idx_demo_requests_status", columnList = "status"),
                @Index(name = "idx_demo_requests_created_at", columnList = "created_at")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DemoRequest extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String shopName;

    @Column(nullable = false, length = 50)
    private String phone;

    @Column(nullable = false)
    private String email;

    @Column(columnDefinition = "text")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DemoRequestStatus status;

    /**
     * Slug of the tenant provisioned on approval; null while pending or
     * rejected.
     */
    @Column(length = 100)
    private String tenantSlug;

    private Instant reviewedAt;
}
