package com.scm.common.infrastructure.tenant;

import com.scm.common.infrastructure.security.authentication.UserPrincipal;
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