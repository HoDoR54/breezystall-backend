package com.breezystall.platform.rbac.dto.req;

import lombok.Builder;

@Builder
public record UpdatePlatformPermissionRequest(

        String resource,

        String action,

        String description

) {
}