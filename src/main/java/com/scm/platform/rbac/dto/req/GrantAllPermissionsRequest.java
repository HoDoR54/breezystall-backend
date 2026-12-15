package com.scm.platform.rbac.dto.req;

import lombok.Builder;

import java.util.UUID;

@Builder
public record GrantAllPermissionsRequest(

        UUID roleId

) {
}