package com.breezystall.platform.setting.mapper;

import com.breezystall.common.infrastructure.config.MapperConfiguration;
import com.breezystall.platform.setting.dto.res.PlatformSettingResponse;
import com.breezystall.platform.setting.entity.PlatformSetting;
import org.mapstruct.Mapper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Mapper(config = MapperConfiguration.class)
public interface PlatformSettingMapper {

    PlatformSettingResponse toResponse(PlatformSetting setting);


    default LocalDateTime map(Instant instant) {
        if (instant == null) {
            return null;
        }

        return LocalDateTime.ofInstant(
                instant,
                ZoneId.systemDefault()
        );
    }
}
