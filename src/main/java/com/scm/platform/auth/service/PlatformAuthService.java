package com.scm.platform.auth.service;

import com.scm.common.infrastructure.security.authentication.UserPrincipal;
import com.scm.platform.auth.dto.req.LoginRequest;
import com.scm.platform.auth.dto.req.LogoutRequest;
import com.scm.platform.auth.dto.res.AuthenticatedUserResponse;
import com.scm.platform.auth.dto.res.LoginResponse;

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