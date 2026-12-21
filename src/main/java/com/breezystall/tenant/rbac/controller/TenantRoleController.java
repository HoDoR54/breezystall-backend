package com.breezystall.tenant.rbac.controller;

import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.tenant.rbac.TenantPermissions;
import com.breezystall.tenant.rbac.dto.req.CreateTenantRoleRequest;
import com.breezystall.tenant.rbac.dto.req.UpdateTenantRoleRequest;
import com.breezystall.tenant.rbac.dto.res.TenantRoleResponse;
import com.breezystall.tenant.rbac.service.TenantRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Tenant-scoped role management. Served by the tenant security chain; the
 * tenant comes from the JWT, never from the request.
 */
@RestController
@RequestMapping(ApiPath.API_V1 + "/tenant/roles")
@RequiredArgsConstructor
@Tag(
        name = "Tenant Roles",
        description = "Manage roles within the authenticated tenant"
)
public class TenantRoleController {

    private final TenantRoleService tenantRoleService;


    @RequirePermission(TenantPermissions.TENANT_ROLE_CREATE)
    @Operation(
            summary = "create a tenant role",
            description = "creates a role and optionally grants it permissions."
    )
    @PostMapping
    public TenantRoleResponse create(
            @Valid @RequestBody CreateTenantRoleRequest request
    ) {

        return tenantRoleService.create(request);
    }


    @RequirePermission(TenantPermissions.TENANT_ROLE_READ)
    @Operation(
            summary = "list tenant roles",
            description = "returns a paginated list of the authenticated tenant's roles."
    )
    @GetMapping
    public PageResponseDto<TenantRoleResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return tenantRoleService.getAll(pageRequest);
    }


    @RequirePermission(TenantPermissions.TENANT_ROLE_READ)
    @Operation(
            summary = "get a tenant role",
            description = "returns a single tenant role with its permissions."
    )
    @GetMapping("/{id}")
    public TenantRoleResponse findById(
            @PathVariable UUID id
    ) {

        return tenantRoleService.getById(id);
    }


    @RequirePermission(TenantPermissions.TENANT_ROLE_UPDATE)
    @Operation(
            summary = "update a tenant role",
            description = "updates role information and optionally replaces its permission set."
    )
    @PutMapping("/{id}")
    public TenantRoleResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantRoleRequest request
    ) {

        return tenantRoleService.update(id, request);
    }


    @RequirePermission(TenantPermissions.TENANT_ROLE_DELETE)
    @Operation(
            summary = "delete a tenant role",
            description = "soft deletes a tenant role; system roles and roles still assigned to users cannot be deleted."
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id
    ) {

        tenantRoleService.delete(id);
    }
}
