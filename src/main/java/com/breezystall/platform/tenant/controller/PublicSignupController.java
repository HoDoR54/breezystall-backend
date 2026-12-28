package com.breezystall.platform.tenant.controller;

import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.tenant.dto.req.TenantSignupRequest;
import com.breezystall.platform.tenant.dto.res.TenantSignupResponse;
import com.breezystall.platform.tenant.service.TenantSignupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/public/signup")
@RequiredArgsConstructor
@Tag(name = "Public Signup", description = "Self-service tenant registration for the landing page")
public class PublicSignupController {

    private final TenantSignupService tenantSignupService;


    @Operation(
            summary = "sign up",
            description = "creates a tenant workspace and its owner account, then returns an authenticated session."
    )
    @PostMapping
    public TenantSignupResponse signup(
            @Valid @RequestBody TenantSignupRequest request
    ) {

        return tenantSignupService.signup(request);
    }
}
