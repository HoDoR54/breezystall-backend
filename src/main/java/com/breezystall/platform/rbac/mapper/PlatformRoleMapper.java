package com.breezystall.platform.rbac.mapper;

import com.breezystall.platform.rbac.dto.res.PlatformRoleResponse;
import com.breezystall.platform.rbac.entity.PlatformRole;
import org.springframework.stereotype.Component;

@Component
public class PlatformRoleMapper {


    public PlatformRoleResponse toResponse(PlatformRole role) {

        return new PlatformRoleResponse(
                role.getId(),
                role.getName(),
                role.getDescription(),
                role.isSystem(),
                role.isActive()
        );
    }
}