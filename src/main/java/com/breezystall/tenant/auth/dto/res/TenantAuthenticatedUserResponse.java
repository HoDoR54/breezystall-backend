package com.breezystall.tenant.auth.dto.res;

import com.breezystall.tenant.user.enums.TwoFactorMethod;
import lombok.Builder;

import java.util.Set;
import java.util.UUID;

@Builder
public record TenantAuthenticatedUserResponse(

        UUID id,

        UUID tenantId,

        String firstName,

        String lastName,

        String email,

        RoleResponse role,

        boolean enabled,

        boolean emailVerified,

        boolean twoFactorEnabled,

        TwoFactorMethod twoFactorMethod,

        boolean mustChangePassword,

        Set<String> permissions

) {

    @Builder
    public record RoleResponse(
            UUID id,
            String name
    ) {}
}
