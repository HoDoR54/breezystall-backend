package com.scm.platform.rbac.dto.res;

import java.util.UUID;

public record PlatformRoleResponse(
        UUID id,
        String name,
        String description,
        boolean system,
        boolean active
) {
}