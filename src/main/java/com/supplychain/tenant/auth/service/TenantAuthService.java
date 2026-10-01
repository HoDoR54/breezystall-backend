package com.supplychain.tenant.auth.service;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.tenant.auth.dto.req.TenantLoginRequest;
import com.supplychain.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.supplychain.tenant.auth.dto.res.TenantLoginResponse;

public interface TenantAuthService {

    TenantLoginResponse login(TenantLoginRequest request);

    TenantAuthenticatedUserResponse me(UserPrincipal principal);
}
