package com.breezystall.tenant.user.mapper;

import com.breezystall.common.infrastructure.config.MapperConfiguration;
import com.breezystall.tenant.rbac.entity.TenantRole;
import com.breezystall.tenant.user.dto.res.TenantUserResponse;
import com.breezystall.tenant.user.entity.TenantUser;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface TenantUserMapper {

    TenantUserResponse toResponse(TenantUser user);

    TenantUserResponse.RoleResponse toRoleResponse(TenantRole role);
}
