package com.scm.platform.user.dto.req;

import com.scm.platform.rbac.entity.PlatformRole;
import lombok.Builder;

@Builder
public record CreatePlatformUserRequest(

        String firstName,

        String lastName,

        String email,

        String passwordHash,

        PlatformRole role
) {
}