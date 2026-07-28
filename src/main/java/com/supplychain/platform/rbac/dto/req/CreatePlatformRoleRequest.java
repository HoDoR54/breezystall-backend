package com.supplychain.platform.rbac.dto.req;

import lombok.Builder;

@Builder
public record CreatePlatformRoleRequest(

        String name,

        String description,

        boolean system,

        boolean active

) {
}