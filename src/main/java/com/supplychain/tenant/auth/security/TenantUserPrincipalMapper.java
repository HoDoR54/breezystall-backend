package com.supplychain.tenant.auth.security;

import com.supplychain.common.infrastructure.security.authentication.UserPrincipal;
import com.supplychain.common.shared.type.UserType;
import com.supplychain.tenant.user.entity.TenantUser;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
public class TenantUserPrincipalMapper {

    public UserPrincipal map(
            TenantUser user,
            UUID tenantId,
            Set<String> permissions
    ) {
        return UserPrincipal.builder()
                .userId(user.getId())
                .roleId(user.getRole().getId())
                .tenantId(tenantId)
                .email(user.getEmail())
                .type(UserType.TENANT)
                .enabled(user.isEnabled())
                .password(user.getPasswordHash())
                .permissions(permissions)
                .build();
    }
}
