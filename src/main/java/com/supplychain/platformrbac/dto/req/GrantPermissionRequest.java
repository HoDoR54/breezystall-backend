package com.supplychain.platformrbac.dto.req;

import lombok.Builder;

import java.util.UUID;

@Builder
public record GrantPermissionRequest(

        UUID roleId,

        UUID permissionId

) {
}