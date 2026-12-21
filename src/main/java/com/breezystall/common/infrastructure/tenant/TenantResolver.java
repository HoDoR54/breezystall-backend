package com.breezystall.common.infrastructure.tenant;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TenantResolver {

    private final TenantLookupService tenantLookupService;

    public TenantContext resolve(UserPrincipal principal) {
        if (principal == null || principal.getTenantId() == null) {
            return null;
        }
        return tenantLookupService.resolveActiveTenant(principal.getTenantId());
    }
}