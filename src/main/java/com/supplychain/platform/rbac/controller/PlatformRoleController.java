package com.supplychain.platform.rbac.controller;

import com.supplychain.common.shared.web.ApiPath;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.common.infrastructure.security.authorization.RequirePermission;
import com.supplychain.common.shared.util.PageMapper;
import com.supplychain.platform.rbac.dto.req.CreatePlatformRoleRequest;
import com.supplychain.platform.rbac.dto.req.GrantAllPermissionsRequest;
import com.supplychain.platform.rbac.dto.req.GrantPermissionRequest;
import com.supplychain.platform.rbac.dto.req.UpdatePlatformRoleRequest;
import com.supplychain.platform.rbac.dto.res.PlatformRoleResponse;
import com.supplychain.platform.rbac.mapper.PlatformRoleMapper;
import com.supplychain.platform.rbac.service.PlatformRolePermissionService;
import com.supplychain.platform.rbac.service.PlatformRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/roles")
@RequiredArgsConstructor
@Tag(name = "Platform Roles", description = "Manage platform RBAC roles and their permissions")
public class PlatformRoleController {

    private final PlatformRoleService roleService;
    private final PlatformRolePermissionService rolePermissionService;
    private final PlatformRoleMapper roleMapper;


    @RequirePermission(resource = "platform_role", action = "create")
    @Operation(
            summary = "create a role",
            description = "creates a new platform role. Optionally accepts a 'permissionIds' " +
                    "list to grant existing permissions to the role in the same call."
    )
    @PostMapping
    public PlatformRoleResponse create(
            @RequestBody CreatePlatformRoleRequest request
    ) {

        return roleMapper.toResponse(
                rolePermissionService.createWithPermissions(request)
        );
    }


    @RequirePermission(resource = "platform_role", action = "read")
    @Operation(
            summary = "list roles",
            description = "returns a paginated list of platform roles."
    )
    @GetMapping
    public PageResponseDto<PlatformRoleResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return PageMapper.from(
                roleService.findAll(pageRequest)
                        .map(roleMapper::toResponse)
        );
    }


    @RequirePermission(resource = "platform_role", action = "read")
    @Operation(
            summary = "get a role",
            description = "returns a single role by id."
    )
    @GetMapping("/{id}")
    public PlatformRoleResponse findById(
            @PathVariable UUID id
    ) {

        return roleMapper.toResponse(
                roleService.findById(id)
        );
    }


    @RequirePermission(resource = "platform_role", action = "update")
    @Operation(
            summary = "update a role",
            description = "updates an existing, non-system role."
    )
    @PutMapping("/{id}")
    public PlatformRoleResponse update(
            @PathVariable UUID id,
            @RequestBody UpdatePlatformRoleRequest request
    ) {

        return roleMapper.toResponse(
                roleService.update(id, request)
        );
    }


    @RequirePermission(resource = "platform_role", action = "delete")
    @Operation(
            summary = "delete a role",
            description = "deletes a non-system role by id."
    )
    @DeleteMapping("/{id}")
    public void delete(
            @PathVariable UUID id
    ) {

        roleService.delete(id);
    }


    @RequirePermission(resource = "platform_role", action = "manage_permissions")
    @Operation(
            summary = "list role permissions",
            description = "returns the resource:action permission keys granted to a role."
    )
    @GetMapping("/{id}/permissions")
    public Set<String> getPermissions(
            @PathVariable UUID id
    ) {

        return rolePermissionService.getPermissionKeys(id);
    }


    @RequirePermission(resource = "platform_role", action = "manage_permissions")
    @Operation(
            summary = "grant a permission",
            description = "assigns a single permission to a role."
    )
    @PostMapping("/{id}/permissions/{permissionId}")
    public void grantPermission(
            @PathVariable UUID id,
            @PathVariable UUID permissionId
    ) {

        rolePermissionService.grantPermission(
                GrantPermissionRequest.builder()
                        .roleId(id)
                        .permissionId(permissionId)
                        .build()
        );
    }


    @RequirePermission(resource = "platform_role", action = "manage_permissions")
    @Operation(
            summary = "grant all permissions",
            description = "assigns every existing permission to a role."
    )
    @PostMapping("/{id}/permissions/all")
    public void grantAllPermissions(
            @PathVariable UUID id
    ) {

        rolePermissionService.grantAllPermissions(
                GrantAllPermissionsRequest.builder()
                        .roleId(id)
                        .build()
        );
    }


    @RequirePermission(resource = "platform_role", action = "manage_permissions")
    @Operation(
            summary = "revoke a permission",
            description = "removes a single permission from a role."
    )
    @DeleteMapping("/{id}/permissions/{permissionId}")
    public void revokePermission(
            @PathVariable UUID id,
            @PathVariable UUID permissionId
    ) {

        rolePermissionService.revokePermission(id, permissionId);
    }
}