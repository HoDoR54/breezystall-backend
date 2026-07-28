package com.supplychain.common.security.authentication;

import com.supplychain.platformrbac.service.PlatformRolePermissionService;
import com.supplychain.platformuser.entity.PlatformUser;
import com.supplychain.platformuser.service.PlatformUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final PlatformUserService platformUserService;
    private final PlatformRolePermissionService rolePermissionService;


    @Override
    public UserDetails loadUserByUsername(String email) {

        PlatformUser user = platformUserService.findByEmail(email);

        Set<String> permissions =
                rolePermissionService.getPermissionKeys(
                        user.getRole().getId()
                );


        return UserPrincipal.from(
                user,
                permissions
        );
    }
}