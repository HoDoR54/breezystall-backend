package com.supplychain.tenant.auth.controller;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.common.shared.web.ApiPath;
import com.supplychain.tenant.auth.dto.req.TenantLoginRequest;
import com.supplychain.tenant.auth.dto.req.TenantTokenRequest;
import com.supplychain.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.supplychain.tenant.auth.dto.res.TenantLoginResponse;
import com.supplychain.tenant.auth.service.TenantAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/tenant/auth")
@RequiredArgsConstructor
@Tag(
        name = "Tenant Auth",
        description = "Authenticate tenant users"
)
public class TenantAuthController {

    private final TenantAuthService tenantAuthService;


    @Operation(
            summary = "tenant login",
            description = "exchanges tenant credentials for an access token scoped to the tenant."
    )
    @PostMapping("/login")
    public TenantLoginResponse login(
            @Valid @RequestBody TenantLoginRequest request
    ) {

        return tenantAuthService.login(request);
    }


    @Operation(
            summary = "refresh tenant token",
            description = "exchanges a stored refresh token for a new access/refresh token pair."
    )
    @PostMapping("/refresh")
    public TenantLoginResponse refresh(
            @Valid @RequestBody TenantTokenRequest request
    ) {

        return tenantAuthService.refresh(request);
    }


    @Operation(
            summary = "tenant logout",
            description = "revokes the given refresh token in the tenant database."
    )
    @PostMapping("/logout")
    public void logout(
            @Valid @RequestBody TenantTokenRequest request
    ) {

        tenantAuthService.logout(request);
    }


    @Operation(
            summary = "current tenant user",
            description = "returns the authenticated tenant user with its resolved permissions."
    )
    @GetMapping("/me")
    public TenantAuthenticatedUserResponse me(
            @AuthenticationPrincipal UserPrincipal principal
    ) {

        return tenantAuthService.me(principal);
    }
}
