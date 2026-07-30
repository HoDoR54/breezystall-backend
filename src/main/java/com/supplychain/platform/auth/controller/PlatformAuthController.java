package com.supplychain.platform.auth.controller;

import com.supplychain.common.constant.ApiPath;
import com.supplychain.common.security.authentication.UserPrincipal;
import com.supplychain.platform.auth.dto.req.LoginRequest;
import com.supplychain.platform.auth.dto.res.AuthenticatedUserResponse;
import com.supplychain.platform.auth.dto.res.LoginResponse;
import com.supplychain.platform.auth.service.PlatformAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/auth")@RequiredArgsConstructor
public class PlatformAuthController {

    private final PlatformAuthService platformAuthService;

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request
    ) {
        return platformAuthService.login(request);
    }

    @GetMapping("/me")
    public AuthenticatedUserResponse me(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return platformAuthService.me(principal);
    }

}