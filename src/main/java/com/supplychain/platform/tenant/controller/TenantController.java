package com.supplychain.platform.tenant.controller;

import com.supplychain.common.infrastructure.security.authorization.RequirePermission;
import com.supplychain.common.shared.web.ApiPath;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.platform.rbac.PlatformPermissions;
import com.supplychain.platform.tenant.dto.req.CreateTenantRequest;
import com.supplychain.platform.tenant.dto.req.UpdateTenantRequest;
import com.supplychain.platform.tenant.dto.res.TenantCreatedResponse;
import com.supplychain.platform.tenant.dto.res.TenantResponse;
import com.supplychain.platform.tenant.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/tenants")
@RequiredArgsConstructor
@Tag(
        name = "Tenants",
        description = "Manage tenants"
)
public class TenantController {

    private final TenantService tenantService;


    @RequirePermission(PlatformPermissions.TENANT_CREATE)
    @Operation(
            summary = "create a tenant",
            description = "creates a new tenant and returns the root user's temporary password."
    )
    @PostMapping
    public TenantCreatedResponse create(
            @Valid @RequestBody CreateTenantRequest request
    ) {

        return tenantService.create(request);
    }


    @RequirePermission(PlatformPermissions.TENANT_READ)
    @Operation(
            summary = "list tenants",
            description = "returns a paginated list of tenants."
    )
    @GetMapping
    public PageResponseDto<TenantResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return tenantService.getAll(pageRequest);
    }


    @RequirePermission(PlatformPermissions.TENANT_READ)
    @Operation(
            summary = "get a tenant",
            description = "returns a single tenant by id."
    )
    @GetMapping("/{id}")
    public TenantResponse findById(
            @PathVariable UUID id
    ) {

        return tenantService.getById(id);
    }


    @RequirePermission(PlatformPermissions.TENANT_UPDATE)
    @Operation(
            summary = "update a tenant",
            description = "updates tenant information."
    )
    @PutMapping("/{id}")
    public TenantResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantRequest request
    ) {

        return tenantService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.TENANT_SUSPEND)
    @Operation(
            summary = "suspend a tenant",
            description = "suspends an active tenant."
    )
    @PatchMapping("/{id}/suspend")
    public void suspend(
            @PathVariable UUID id
    ) {

        tenantService.suspend(id);
    }


    @RequirePermission(PlatformPermissions.TENANT_MIGRATE)
    @Operation(
            summary = "migrate a tenant database",
            description = "runs pending tenant database migrations. Safe to call repeatedly."
    )
    @PostMapping("/{id}/migrate")
    public TenantResponse migrate(
            @PathVariable UUID id
    ) {

        return tenantService.migrate(id);
    }


    @RequirePermission(PlatformPermissions.TENANT_SUSPEND)
    @Operation(
            summary = "unsuspend a tenant",
            description = "reactivates a suspended tenant."
    )
    @PatchMapping("/{id}/unsuspend")
    public void unsuspend(
            @PathVariable UUID id
    ) {

        tenantService.unsuspend(id);
    }
}