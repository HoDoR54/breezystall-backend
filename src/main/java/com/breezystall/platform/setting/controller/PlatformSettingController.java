package com.breezystall.platform.setting.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.rbac.PlatformPermissions;
import com.breezystall.platform.setting.dto.req.UpsertPlatformSettingRequest;
import com.breezystall.platform.setting.dto.res.PlatformSettingResponse;
import com.breezystall.platform.setting.service.PlatformSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/settings")
@RequiredArgsConstructor
@Tag(
        name = "Platform Settings",
        description = "Manage platform-level settings"
)
public class PlatformSettingController {

    private final PlatformSettingService settingService;


    @RequirePermission(PlatformPermissions.SETTING_UPDATE)
    @Operation(
            summary = "create or update a setting",
            description = "creates a new platform setting or updates its value if the key already exists."
    )
    @Audit(
            action = "UPSERT",
            resource = "PLATFORM_SETTING",
            description = "Create or update a platform setting"
    )
    @PutMapping("/{key}")
    public PlatformSettingResponse upsert(
            @PathVariable String key,
            @Valid @RequestBody UpsertPlatformSettingRequest request
    ) {

        return settingService.upsert(key, request);
    }


    @RequirePermission(PlatformPermissions.SETTING_READ)
    @Operation(
            summary = "list platform settings",
            description = "returns a paginated list of platform settings."
    )
    @GetMapping
    public PageResponseDto<PlatformSettingResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return settingService.getAll(pageRequest);
    }


    @RequirePermission(PlatformPermissions.SETTING_READ)
    @Operation(
            summary = "get a setting by key",
            description = "returns a single platform setting by key."
    )
    @GetMapping("/{key}")
    public PlatformSettingResponse findByKey(
            @PathVariable String key
    ) {

        return settingService.getByKey(key);
    }


    @RequirePermission(PlatformPermissions.SETTING_DELETE)
    @Operation(
            summary = "delete a setting",
            description = "deletes a platform setting by key."
    )
    @Audit(
            action = "DELETE",
            resource = "PLATFORM_SETTING",
            description = "Delete a platform setting"
    )
    @DeleteMapping("/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteByKey(
            @PathVariable String key
    ) {

        settingService.deleteByKey(key);
    }
}
