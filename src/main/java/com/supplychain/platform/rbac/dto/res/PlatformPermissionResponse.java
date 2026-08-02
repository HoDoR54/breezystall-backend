package com.supplychain.platform.rbac.dto.res;

import java.util.UUID;

public record PlatformPermissionResponse(
        UUID id,
        String resource,
        String action,
        String description,
        String permission
) {
}