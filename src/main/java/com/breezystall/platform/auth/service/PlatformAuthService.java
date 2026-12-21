package com.breezystall.platform.auth.service;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.platform.auth.dto.req.LoginRequest;
import com.breezystall.platform.auth.dto.req.LogoutRequest;
import com.breezystall.platform.auth.dto.res.AuthenticatedUserResponse;
import com.breezystall.platform.auth.dto.res.LoginResponse;

public interface PlatformAuthService {

    LoginResponse login(
            LoginRequest request
    );


    AuthenticatedUserResponse me(
            UserPrincipal principal
    );


    LoginResponse refresh(
            String refreshToken
    );


    void logout(
            LogoutRequest request
    );
}