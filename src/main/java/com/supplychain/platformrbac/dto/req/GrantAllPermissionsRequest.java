package com.supplychain.platformrbac.dto.req;

import lombok.Builder;

import java.util.UUID;

@Builder
public record GrantAllPermissionsRequest(

        UUID roleId

) {
}