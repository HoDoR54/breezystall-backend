package com.breezystall.platform.tenant.dto.res;

/**
 * One tenant schema migration as defined on the classpath
 * ({@code db/migration/tenant}), independent of any tenant database. Returned
 * by {@code GET /api/v1/platform/tenants/migrations}.
 */
public record MigrationCatalogEntry(

        String version,

        String description,

        String type,

        String script
) {}
