package com.supplychain.platform.rbac.controller;

import com.supplychain.common.security.authorization.RequirePermission;
import com.supplychain.platform.rbac.dto.req.CreatePlatformPermissionRequest;
import com.supplychain.platform.rbac.dto.req.UpdatePlatformPermissionRequest;
import com.supplychain.platform.rbac.dto.res.PlatformPermissionResponse;
import com.supplychain.platform.rbac.mapper.PlatformPermissionMapper;
import com.supplychain.platform.rbac.service.PlatformPermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/platform/permissions")
@RequiredArgsConstructor
@Tag(name = "Platform Permissions", description = "Manage platform RBAC permissions")
public class PlatformPermissionController {

    private final PlatformPermissionService permissionService;
    private final PlatformPermissionMapper permissionMapper;


    @RequirePermission(resource = "platform_permission", action = "read")
    @Operation(
            summary = "list permissions",
            description = "returns all platform permissions."
    )
    @GetMapping
    public List<PlatformPermissionResponse> findAll() {

        return permissionService.findAll()
                .stream()
                .map(permissionMapper::toResponse)
                .toList();
    }


    @RequirePermission(resource = "platform_permission", action = "read")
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