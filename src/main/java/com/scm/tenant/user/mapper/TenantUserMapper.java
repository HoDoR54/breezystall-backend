package com.scm.tenant.user.mapper;

import com.scm.common.infrastructure.config.MapperConfiguration;
import com.scm.tenant.rbac.entity.TenantRole;
import com.scm.tenant.user.dto.res.TenantUserResponse;
import com.scm.tenant.user.entity.TenantUser;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface TenantUserMapper {

    TenantUserResponse toResponse(TenantUser user);

    TenantUserResponse.RoleResponse toRoleResponse(TenantRole role);
}
