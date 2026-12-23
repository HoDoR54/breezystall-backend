package com.breezystall.common.infrastructure.storage.file;

import java.util.Objects;
import java.util.UUID;

/**
 * Server-side context used to namespace uploaded object keys. Clients never
 * choose or see the final key directly.
 */
public record FileUploadContext(
        FileUploadScope scope,
        UUID tenantId,
        UUID userId
) {

    public FileUploadContext {
        Objects.requireNonNull(scope, "scope");
        if (scope == FileUploadScope.TENANT) {
            Objects.requireNonNull(tenantId, "tenantId");
        }
    }

    public static FileUploadContext platform(UUID userId) {
        return new FileUploadContext(FileUploadScope.PLATFORM, null, userId);
    }

    public static FileUploadContext tenant(UUID tenantId, UUID userId) {
        return new FileUploadContext(FileUploadScope.TENANT, tenantId, userId);
    }
}
