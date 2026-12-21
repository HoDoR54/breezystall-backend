package com.breezystall.platform.tenant.dto.res;

import java.time.LocalDateTime;

/**
 * One entry of a tenant database's Flyway migration history, as returned by
 * {@code GET /api/v1/platform/tenants/{id}/migrations}.
 */
public record TenantMigrationResponse(

        String version,

        String description,

        String type,

        String state,

        Integer installedRank,

        LocalDateTime installedOn,

        Integer executionTime
) {}
