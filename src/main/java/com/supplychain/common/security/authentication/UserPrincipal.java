package com.supplychain.common.security.authentication;

import com.supplychain.common.type.UserType;
import com.supplychain.platformuser.entity.PlatformUser;
import lombok.Builder;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class UserPrincipal implements UserDetails {

    private final UUID userId;
    private final UUID roleId;
    private final UUID tenantId;
    private final String email;
    private final UserType type;
    private final boolean enabled;
    private final String password;

    public static UserPrincipal from(PlatformUser user) {
        return UserPrincipal.builder()
                .userId(user.getId())
                .roleId(user.getRole().getId())
                .email(user.getEmail())
                .enabled(user.isEnabled())
                .password(user.getPasswordHash())
                .build();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}