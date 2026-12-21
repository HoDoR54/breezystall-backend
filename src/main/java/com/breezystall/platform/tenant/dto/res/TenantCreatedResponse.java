package com.breezystall.platform.tenant.dto.res;

import com.breezystall.platform.tenant.enums.TenantStatus;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Returned only by tenant creation, so it carries the credentials of the root
 * user that was provisioned alongside the tenant.
 */
public record TenantCreatedResponse(

        UUID id,

        String name,

        String slug,

        TenantStatus status,

        String contactEmail,

        String contactPhone,

        String databaseName,

        LocalDateTime createdAt,

        LocalDateTime updatedAt,

        TenantMigrationStatus migration,

        RootUserResponse rootUser
) {

    public record RootUserResponse(

            UUID id,

            String email,

            String temporaryPassword
    ) {}
}
