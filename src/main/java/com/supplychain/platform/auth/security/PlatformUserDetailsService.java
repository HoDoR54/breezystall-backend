package com.supplychain.platform.auth.security;

import com.supplychain.platform.rbac.service.PlatformRolePermissionService;
import com.supplychain.platform.user.entity.PlatformUser;
import com.supplychain.platform.user.service.PlatformUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class PlatformUserDetailsService implements UserDetailsService {

    private final PlatformUserService platformUserService;
    private final PlatformRolePermissionService rolePermissionService;
    private final PlatformUserPrincipalMapper principalMapper;

    @Override
    public UserDetails loadUserByUsername(String email) {
        PlatformUser user = platformUserService.findByEmail(email);

        Set<String> permissions =
                rolePermissionService.getPermissionKeys(user.getRole().getId());

        return principalMapper.map(user, permissions);
    }
}