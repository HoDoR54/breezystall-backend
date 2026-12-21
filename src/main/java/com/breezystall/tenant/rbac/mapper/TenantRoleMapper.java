package com.breezystall.tenant.rbac.mapper;

import com.breezystall.common.infrastructure.config.MapperConfiguration;
import com.breezystall.tenant.rbac.dto.res.TenantPermissionResponse;
import com.breezystall.tenant.rbac.dto.res.TenantRoleResponse;
import com.breezystall.tenant.rbac.entity.TenantPermission;
import com.breezystall.tenant.rbac.entity.TenantRole;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MapperConfiguration.class)
public interface TenantRoleMapper {

    TenantRoleResponse toResponse(
            TenantRole role,
            List<TenantPermission> permissions
    );

    @Mapping(target = "key", expression = "java(permission.key())")
    TenantPermissionResponse toPermissionResponse(TenantPermission permission);
}
