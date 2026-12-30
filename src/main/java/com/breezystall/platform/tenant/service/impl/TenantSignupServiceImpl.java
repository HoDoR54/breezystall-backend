package com.breezystall.platform.tenant.service.impl;

import com.breezystall.platform.tenant.dto.req.TenantSignupRequest;
import com.breezystall.platform.tenant.dto.res.TenantSignupResponse;
import com.breezystall.platform.tenant.service.TenantSignupProvisioner;
import com.breezystall.platform.tenant.service.TenantSignupService;
import com.breezystall.tenant.auth.dto.req.TenantLoginRequest;
import com.breezystall.tenant.auth.dto.res.TenantLoginResponse;
import com.breezystall.tenant.auth.service.TenantAuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TenantSignupServiceImpl implements TenantSignupService {

    private final TenantSignupProvisioner tenantSignupProvisioner;
    private final TenantAuthService tenantAuthService;


    @Override
    public TenantSignupResponse signup(TenantSignupRequest request) {

        // Self-service signup: the owner picked their own password, so no
        // forced first-login reset.
        String slug = tenantSignupProvisioner.provision(request, false);

        // Runs after the provisioning transaction has committed — login sets
        // TenantContextHolder itself and must not share the master connection.
        TenantLoginRequest loginRequest = new TenantLoginRequest();
        loginRequest.setTenantSlug(slug);
        loginRequest.setEmail(request.getEmail().trim());
        loginRequest.setPassword(request.getPassword());

        TenantLoginResponse session = tenantAuthService.login(loginRequest);

        return new TenantSignupResponse(slug, session);
    }
}
