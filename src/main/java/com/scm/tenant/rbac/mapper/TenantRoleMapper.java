package com.scm.tenant.rbac.mapper;

import com.scm.common.infrastructure.config.MapperConfiguration;
import com.scm.tenant.rbac.dto.res.TenantPermissionResponse;
import com.scm.tenant.rbac.dto.res.TenantRoleResponse;
import com.scm.tenant.rbac.entity.TenantPermission;
import com.scm.tenant.rbac.entity.TenantRole;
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
