package com.breezystall.platform.rbac.dto.req;

import lombok.Builder;

import java.util.List;
import java.util.UUID;

@Builder
public record CreatePlatformRoleRequest(

        String name,

        String description,

        boolean system,

        boolean active,

        List<UUID> permissionIds

) {
}