package com.supplychain.tenant.user.mapper;

import com.supplychain.common.infrastructure.config.MapperConfiguration;
import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.user.dto.res.TenantUserResponse;
import com.supplychain.tenant.user.entity.TenantUser;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface TenantUserMapper {

    TenantUserResponse toResponse(TenantUser user);

    TenantUserResponse.RoleResponse toRoleResponse(TenantRole role);
}
