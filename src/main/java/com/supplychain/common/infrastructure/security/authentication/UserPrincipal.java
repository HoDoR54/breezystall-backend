package com.supplychain.common.infrastructure.security.authentication;

import com.supplychain.common.shared.type.UserType;
import com.supplychain.platform.user.entity.PlatformUser;
import lombok.Builder;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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

    // "resource:action" strings — loaded from the DB at login, carried
    // in the JWT thereafter so the auth filter never hits the DB.
    @Builder.Default
    private final Set<String> permissions = Set.of();

    public static UserPrincipal from(
            PlatformUser user,
            Set<String> permissions
    ) {
        return UserPrincipal.builder()
                .userId(user.getId())
                .roleId(user.getRole().getId())
                .tenantId(null)
                .email(user.getEmail())
                .type(UserType.PLATFORM)
                .enabled(user.isEnabled())
                .password(user.getPasswordHash())
                .permissions(permissions)
                .build();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return permissions.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableSet());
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