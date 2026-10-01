package com.supplychain.tenant.auth.dto.res;

import lombok.Builder;

@Builder
public record TenantLoginResponse(

        String accessToken,

        String refreshToken,

        Long expiresIn,

        TenantAuthenticatedUserResponse user

) {}
