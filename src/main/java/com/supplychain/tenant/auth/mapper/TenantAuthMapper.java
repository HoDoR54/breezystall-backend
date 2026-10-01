package com.supplychain.tenant.auth.mapper;

import com.supplychain.common.infrastructure.config.MapperConfiguration;
import com.supplychain.tenant.auth.dto.res.TenantAuthenticatedUserResponse;
import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.user.entity.TenantUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Set;
import java.util.UUID;

@Mapper(config = MapperConfiguration.class)
public interface TenantAuthMapper {

    @Mapping(target = "tenantId", source = "tenantId")
    @Mapping(target = "permissions", source = "permissions")
    @Mapping(target = "role", source = "user.role")
    TenantAuthenticatedUserResponse toAuthenticatedUser(
            TenantUser user,
            UUID tenantId,
            Set<String> permissions
    );

    TenantAuthenticatedUserResponse.RoleResponse toRoleResponse(TenantRole role);
}
