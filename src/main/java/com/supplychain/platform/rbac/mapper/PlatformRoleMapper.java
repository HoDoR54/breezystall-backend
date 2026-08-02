package com.supplychain.platform.rbac.mapper;

import com.supplychain.platform.rbac.dto.res.PlatformRoleResponse;
import com.supplychain.platform.rbac.entity.PlatformRole;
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