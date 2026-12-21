package com.breezystall.platform.tenant.dto.res;

import com.breezystall.platform.tenant.enums.TenantMigrationState;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Summary of a tenant database's Flyway migration state, embedded in tenant
 * responses. All counts are zero and all migration fields null when
 * {@link #state} is {@link TenantMigrationState#UNAVAILABLE} (database
 * missing or unreachable).
 */
@Getter
@Builder
public class TenantMigrationStatus {

    private String lastMigrationId;

    private String lastMigration;

    private LocalDateTime lastMigratedAt;

    private int behindBy;

    private int appliedCount;

    private int totalCount;

    private TenantMigrationState state;
}
