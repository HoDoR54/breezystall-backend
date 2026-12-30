package com.breezystall.platform.auth.security;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.shared.type.UserType;
import com.breezystall.platform.user.entity.PlatformUser;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class PlatformUserPrincipalMapper {

    public UserPrincipal map(PlatformUser user, Set<String> permissions) {
        return UserPrincipal.builder()
                .userId(user.getId())
                .roleId(user.getRole().getId())
                .tenantId(null)
                .email(user.getEmail())
                .type(UserType.PLATFORM)
                .enabled(user.isEnabled())
                .mustChangePassword(user.isMustChangePassword())
                .password(user.getPasswordHash())
                .permissions(permissions)
                .build();
    }
}