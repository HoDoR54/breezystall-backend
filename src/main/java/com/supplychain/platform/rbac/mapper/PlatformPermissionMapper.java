package com.supplychain.platform.rbac.mapper;

import com.supplychain.platform.rbac.dto.res.PlatformPermissionResponse;
import com.supplychain.platform.rbac.entity.PlatformPermission;
import org.springframework.stereotype.Component;

@Component
public class PlatformPermissionMapper {


    public PlatformPermissionResponse toResponse(PlatformPermission permission) {

        return new PlatformPermissionResponse(
                permission.getId(),
                permission.getResource(),
                permission.getAction(),
                permission.getDescription(),
                permission.getPermission()
        );
    }
}