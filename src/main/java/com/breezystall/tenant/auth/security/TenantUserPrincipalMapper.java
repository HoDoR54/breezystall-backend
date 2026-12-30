package com.breezystall.tenant.auth.security;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.shared.type.UserType;
import com.breezystall.tenant.user.entity.TenantUser;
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
                .mustChangePassword(user.isMustChangePassword())
                .password(user.getPasswordHash())
                .permissions(permissions)
                .build();
    }
}
