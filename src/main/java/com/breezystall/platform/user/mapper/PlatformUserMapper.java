package com.breezystall.platform.user.mapper;

import com.breezystall.common.infrastructure.config.MapperConfiguration;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.user.dto.res.PlatformUserResponse;
import com.breezystall.platform.user.entity.PlatformUser;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface PlatformUserMapper {

    PlatformUserResponse toResponse(PlatformUser user);

    PlatformUserResponse.RoleResponse toRoleResponse(PlatformRole role);
}
