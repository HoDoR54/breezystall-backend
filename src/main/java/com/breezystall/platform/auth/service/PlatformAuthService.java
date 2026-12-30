package com.breezystall.platform.auth.service;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.platform.auth.dto.req.ChangePasswordRequest;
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


    /**
     * Self-service password change. Verifies the current password, updates the
     * credential (clearing {@code mustChangePassword}), and revokes refresh
     * tokens so other sessions must re-authenticate.
     */
    void changePassword(
            UserPrincipal principal,
            ChangePasswordRequest request
    );


    LoginResponse refresh(
            String refreshToken
    );


    void logout(
            LogoutRequest request
    );
}