package com.breezystall.platform.auth.mapper;

import com.breezystall.platform.auth.dto.res.AuthenticatedUserResponse;
import com.breezystall.platform.user.entity.PlatformUser;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class PlatformAuthMapper {


    public AuthenticatedUserResponse toAuthenticatedUser(
            PlatformUser user,
            Set<String> permissions
    ) {

        return AuthenticatedUserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(
                        AuthenticatedUserResponse.RoleResponse.builder()
                                .id(user.getRole().getId())
                                .name(user.getRole().getName())
                                .build()
                )
                .mustChangePassword(user.isMustChangePassword())
                .permissions(permissions)
                .build();
    }
}