package com.scm.platform.user.mapper;

import com.scm.common.infrastructure.config.MapperConfiguration;
import com.scm.platform.rbac.entity.PlatformRole;
import com.scm.platform.user.dto.res.PlatformUserResponse;
import com.scm.platform.user.entity.PlatformUser;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface PlatformUserMapper {

    PlatformUserResponse toResponse(PlatformUser user);

    PlatformUserResponse.RoleResponse toRoleResponse(PlatformRole role);
}
