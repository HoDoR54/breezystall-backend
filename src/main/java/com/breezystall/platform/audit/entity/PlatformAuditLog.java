package com.breezystall.platform.audit.entity;

import com.breezystall.common.infrastructure.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "platform_audit_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformAuditLog extends BaseEntity {

    @Column(nullable = false)
    private String requestId;


    private UUID userId;


    @Column(nullable = false)
    private String action;


    @Column(nullable = false)
    private String resource;


    private UUID entityId;


    @Column(columnDefinition = "TEXT")
    private String description;


    @Column(nullable = false)
    private boolean success;


    private String ipAddress;


    @Column(columnDefinition = "TEXT")
    private String userAgent;


    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String metadata;
}