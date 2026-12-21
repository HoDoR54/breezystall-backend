package com.breezystall.platform.rbac.dto.req;

import lombok.Builder;

@Builder
public record CreatePlatformPermissionRequest(

        String resource,

        String action,

        String description

) {
}