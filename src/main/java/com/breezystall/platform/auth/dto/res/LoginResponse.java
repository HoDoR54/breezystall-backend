package com.breezystall.platform.auth.dto.res;

import lombok.Builder;

@Builder
public record LoginResponse(

        String accessToken,

        String refreshToken,

        Long expiresIn,

        AuthenticatedUserResponse user

) {}