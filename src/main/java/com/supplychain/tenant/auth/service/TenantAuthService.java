package com.supplychain.tenant.auth.service;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.tenant.auth.dto.req.TenantLoginRequest;
import com.supplychain.tenant.auth.dto.req.TenantTokenRequest;
import com.supplychain.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.supplychain.tenant.auth.dto.res.TenantLoginResponse;

public interface TenantAuthService {

    TenantLoginResponse login(TenantLoginRequest request);

    TenantLoginResponse refresh(TenantTokenRequest request);

    void logout(TenantTokenRequest request);

    TenantAuthenticatedUserResponse me(UserPrincipal principal);
}
