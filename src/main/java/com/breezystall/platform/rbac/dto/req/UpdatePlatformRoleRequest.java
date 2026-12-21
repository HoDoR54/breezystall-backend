package com.breezystall.platform.rbac.dto.req;

import lombok.Builder;

@Builder
public record UpdatePlatformRoleRequest(

        String name,

        String description,

        boolean active

) {
}