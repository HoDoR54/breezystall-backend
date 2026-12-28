package com.breezystall.platform.tenant.service;

import com.breezystall.platform.tenant.dto.req.TenantSignupRequest;
import com.breezystall.platform.tenant.dto.res.TenantSignupResponse;

public interface TenantSignupService {

    /**
     * Provisions a new tenant and its owner account, then returns an
     * authenticated session for immediate sign-in.
     */
    TenantSignupResponse signup(TenantSignupRequest request);
}
