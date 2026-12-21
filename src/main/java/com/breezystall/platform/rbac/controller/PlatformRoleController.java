package com.breezystall.platform.rbac.controller;

import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.platform.rbac.PlatformPermissions;
import com.breezystall.platform.rbac.dto.req.CreatePlatformRoleRequest;
import com.breezystall.platform.rbac.dto.req.GrantAllPermissionsRequest;
import com.breezystall.platform.rbac.dto.req.GrantPermissionRequest;
import com.breezystall.platform.rbac.dto.req.UpdatePlatformRoleRequest;
import com.breezystall.platform.rbac.dto.req.UpdateRolePermissionsRequest;
import com.breezystall.platform.rbac.dto.res.PlatformRoleResponse;
import com.breezystall.platform.rbac.mapper.PlatformRoleMapper;
import com.breezystall.platform.rbac.service.PlatformRolePermissionService;
import com.breezystall.platform.rbac.service.PlatformRoleService;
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


    @RequirePermission({
            PlatformPermissions.ROLE_CREATE,
            PlatformPermissions.ROLE_MANAGE_PERMISSIONS
    })
    @Operation(
            summary = "create a role",
            description = "creates a new platform role. Optionally accepts a 'permissionIds' " +
                    "list to grant existing permissions to the role in the same call."
    )
    @Audit(
            action = "CREATE",
            resource = "PLATFORM_ROLE",
            description = "Create a platform role",
            entityId = "#result.id()"
    )
    @PostMapping
    public PlatformRoleResponse create(
            @RequestBody CreatePlatformRoleRequest request
    ) {

        return roleMapper.toResponse(
                rolePermissionService.createWithPermissions(request)
        );
    }


    @RequirePermission(PlatformPermissions.ROLE_READ)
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


    @RequirePermission(PlatformPermissions.ROLE_READ)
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


    @RequirePermission({
            PlatformPermissions.ROLE_UPDATE,
            PlatformPermissions.ROLE_MANAGE_PERMISSIONS
    })
    @Operation(
            summary = "update a role",
            description = "updates an existing, non-system role."
    )
    @Audit(
            action = "UPDATE",
            resource = "PLATFORM_ROLE",
            description = "Update a platform role",
            entityId = "#result.id()"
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


    @RequirePermission(PlatformPermissions.ROLE_DELETE)
    @Operation(
            summary = "delete a role",
            description = "deletes a non-system role by id."
    )
    @Audit(
            action = "DELETE",
            resource = "PLATFORM_ROLE",
            description = "Delete a platform role",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    public void delete(
            @PathVariable UUID id
    ) {

        roleService.delete(id);
    }


    @RequirePermission(PlatformPermissions.ROLE_MANAGE_PERMISSIONS)
    @Operation(
            summary = "sync role permissions",
            description = "replaces the role's permission set with the provided permission ids. " +
                    "Returns the resulting resource:action permission keys."
    )
    @Audit(
            action = "SYNC",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Sync permissions for a platform role",
            entityId = "#id"
    )
    @PutMapping("/{id}/permissions")
    public Set<String> syncPermissions(
            @PathVariable UUID id,
            @RequestBody UpdateRolePermissionsRequest request
    ) {

        return rolePermissionService.syncPermissions(id, request);
    }


    @RequirePermission(PlatformPermissions.ROLE_MANAGE_PERMISSIONS)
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


    @RequirePermission(PlatformPermissions.ROLE_MANAGE_PERMISSIONS)
    @Operation(
            summary = "grant a permission",
            description = "assigns a single permission to a role."
    )
    @Audit(
            action = "GRANT",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Grant a permission to a platform role",
            entityId = "#id"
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


    @RequirePermission(PlatformPermissions.ROLE_MANAGE_PERMISSIONS)
    @Operation(
            summary = "grant all permissions",
            description = "assigns every existing permission to a role."
    )
    @Audit(
            action = "GRANT_ALL",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Grant all permissions to a platform role",
            entityId = "#id"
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


    @RequirePermission(PlatformPermissions.ROLE_MANAGE_PERMISSIONS)
    @Operation(
            summary = "revoke a permission",
            description = "removes a single permission from a role."
    )
    @Audit(
            action = "REVOKE",
            resource = "PLATFORM_ROLE_PERMISSION",
            description = "Revoke a permission from a platform role",
            entityId = "#id"
    )
    @DeleteMapping("/{id}/permissions/{permissionId}")
    public void revokePermission(
            @PathVariable UUID id,
            @PathVariable UUID permissionId
    ) {

        rolePermissionService.revokePermission(id, permissionId);
    }
}