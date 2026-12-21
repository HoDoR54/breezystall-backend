package com.scm.platform.tenant.dto.res;

import com.scm.platform.tenant.enums.TenantStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class TenantResponse {

    private UUID id;

    private String name;

    private String slug;

    private TenantStatus status;

    private String contactEmail;

    private String contactPhone;

    private String databaseName;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private TenantMigrationStatus migration;
}