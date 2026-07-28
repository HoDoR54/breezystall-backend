package com.supplychain.common.security.authentication;

import com.supplychain.platformuser.entity.PlatformUser;
import com.supplychain.platformuser.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserService userService;

    @Override
    public UserDetails loadUserByUsername(String email) {

        PlatformUser user = userService.findByEmail(email);

        return UserPrincipal.from(user);
    }
}