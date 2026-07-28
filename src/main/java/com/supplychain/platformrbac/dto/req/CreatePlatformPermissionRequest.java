package com.supplychain.platformrbac.dto.req;

import lombok.Builder;

@Builder
public record CreatePlatformPermissionRequest(

        String resource,

        String action,

        String description

) {
}