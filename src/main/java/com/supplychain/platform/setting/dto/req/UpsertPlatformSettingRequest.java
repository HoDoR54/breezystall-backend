package com.supplychain.platform.setting.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpsertPlatformSettingRequest {

    @NotNull(message = "Setting value is required")
    private String value;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;
}
