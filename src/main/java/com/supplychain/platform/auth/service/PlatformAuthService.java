package com.supplychain.platform.auth.service;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.platform.auth.dto.req.LoginRequest;
import com.supplychain.platform.auth.dto.req.LogoutRequest;
import com.supplychain.platform.auth.dto.res.AuthenticatedUserResponse;
import com.supplychain.platform.auth.dto.res.LoginResponse;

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