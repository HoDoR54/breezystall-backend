package com.breezystall.tenant.auth.dto.res;

import lombok.Builder;

@Builder
public record TenantLoginResponse(

        String accessToken,

        String refreshToken,

        Long expiresIn,

        TenantAuthenticatedUserResponse user,

        /**
         * True when the password was correct but a second factor is required —
         * {@code accessToken}/{@code refreshToken} are then null and the client
         * must exchange {@code twoFactorToken} at {@code /two-factor/verify}.
         */
        Boolean requiresTwoFactor,

        String twoFactorToken

) {}
