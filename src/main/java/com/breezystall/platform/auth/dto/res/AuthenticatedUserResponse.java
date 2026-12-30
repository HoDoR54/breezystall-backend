package com.breezystall.platform.auth.dto.res;

import lombok.Builder;

import java.util.Set;
import java.util.UUID;

@Builder
public record AuthenticatedUserResponse(

        UUID id,

        String firstName,

        String lastName,

        String email,

        RoleResponse role,

        boolean mustChangePassword,

        Set<String> permissions

) {

    @Builder
    public record RoleResponse(
            UUID id,
            String name
    ) {}
}