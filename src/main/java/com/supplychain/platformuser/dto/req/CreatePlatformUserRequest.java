package com.supplychain.platformuser.dto.req;

import com.supplychain.platformrbac.entity.PlatformRole;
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