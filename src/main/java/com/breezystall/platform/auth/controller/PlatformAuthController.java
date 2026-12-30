package com.breezystall.platform.auth.controller;

import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.platform.auth.dto.req.ChangePasswordRequest;
import com.breezystall.platform.auth.dto.req.LoginRequest;
import com.breezystall.platform.auth.dto.req.LogoutRequest;
import com.breezystall.platform.auth.dto.req.RefreshTokenRequest;
import com.breezystall.platform.auth.dto.res.AuthenticatedUserResponse;
import com.breezystall.platform.auth.dto.res.LoginResponse;
import com.breezystall.platform.auth.service.PlatformAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/auth")
@RequiredArgsConstructor
@Tag(name = "Platform Auth", description = "Auth Endpoints for Platform Users")
public class PlatformAuthController {

    private final PlatformAuthService platformAuthService;

    @PostMapping("/login")
    @Operation(
            summary = "login",
            description = "login using email and password."
    )
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request
    ) {
        return platformAuthService.login(request);
    }

    @GetMapping("/me")
    @Operation(
            summary = "get my profile",
            description = "get the detailed information of the currently logged in user."
    )
    public AuthenticatedUserResponse me(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return platformAuthService.me(principal);
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "change password",
            description = "Changes the current user's password after verifying the current password."
    )
    public void changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        platformAuthService.changePassword(principal, request);
    }

    @PostMapping("/refresh")
    @Operation(
            summary = "refresh token",
            description = "refresh access token and revoke refresh token."
    )
    public LoginResponse refresh(
            @RequestBody RefreshTokenRequest request
    ) {

        return platformAuthService.refresh(
                request.refreshToken()
        );
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "logout",
            description = "Revokes the current refresh token."
    )
    public void logout(
            @Valid @RequestBody LogoutRequest request
    ) {
        platformAuthService.logout(request);
    }

}