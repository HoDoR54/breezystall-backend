package com.scm.platform.rbac.controller;

import com.scm.common.shared.web.ApiPath;
import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.common.infrastructure.security.authorization.RequirePermission;
import com.scm.common.shared.util.PageMapper;
import com.scm.platform.rbac.PlatformPermissions;
import com.scm.platform.rbac.dto.res.PlatformPermissionResponse;
import com.scm.platform.rbac.mapper.PlatformPermissionMapper;
import com.scm.platform.rbac.service.PlatformPermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/permissions")
@RequiredArgsConstructor
@Tag(name = "Platform Permissions", description = "Manage platform RBAC permissions")
public class PlatformPermissionController {

    private final PlatformPermissionService permissionService;
    private final PlatformPermissionMapper permissionMapper;


    @RequirePermission(PlatformPermissions.PERMISSION_READ)
    @Operation(
            summary = "list permissions",
            description = "returns a paginated list of platform permissions."
    )
    @GetMapping
    public PageResponseDto<PlatformPermissionResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return PageMapper.from(
                permissionService.findAll(pageRequest)
                        .map(permissionMapper::toResponse)
        );
    }


    @RequirePermission(PlatformPermissions.PERMISSION_READ)
    @Operation(
            summary = "get a permission",
            description = "returns a single permission by id."
    )
    @GetMapping("/{id}")
    public PlatformPermissionResponse findById(
            @PathVariable UUID id
    ) {

        return permissionMapper.toResponse(
                permissionService.findById(id)
        );
    }
}