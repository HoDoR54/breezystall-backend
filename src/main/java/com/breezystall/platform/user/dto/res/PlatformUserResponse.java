package com.breezystall.platform.user.dto.res;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class PlatformUserResponse {

    private UUID id;

    private String firstName;

    private String lastName;

    private String email;

    private RoleResponse role;

    private boolean enabled;

    private boolean emailVerified;

    private boolean mustChangePassword;

    private Instant createdAt;

    private Instant updatedAt;

    @Getter
    @Builder
    public static class RoleResponse {

        private UUID id;

        private String name;
    }
}
