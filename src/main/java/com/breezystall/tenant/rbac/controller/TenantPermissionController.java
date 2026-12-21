package com.breezystall.tenant.rbac.controller;

import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.tenant.rbac.TenantPermissions;
import com.breezystall.tenant.rbac.dto.res.TenantPermissionResponse;
import com.breezystall.tenant.rbac.service.TenantPermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The permission catalog inside the tenant database — the set a role can be
 * granted. Reference data, so it is returned as a plain list.
 */
@RestController
@RequestMapping(ApiPath.API_V1 + "/tenant/permissions")
@RequiredArgsConstructor
@Tag(
        name = "Tenant Permissions",
        description = "List permissions available for tenant role assignment"
)
public class TenantPermissionController {

    private final TenantPermissionService tenantPermissionService;


    @RequirePermission(TenantPermissions.TENANT_ROLE_READ)
    @Operation(
            summary = "list tenant permissions",
            description = "returns every permission defined in the tenant database."
    )
    @GetMapping
    public List<TenantPermissionResponse> findAll() {

        return tenantPermissionService.getAll();
    }
}
