package com.breezystall.platform.setting.dto.res;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class PlatformSettingResponse {

    private UUID id;

    private String key;

    private String value;

    private String description;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
