package com.breezystall.platform.rbac.mapper;

import com.breezystall.platform.rbac.dto.res.PlatformPermissionResponse;
import com.breezystall.platform.rbac.entity.PlatformPermission;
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