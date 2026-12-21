package com.breezystall.platform.tenant.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.rbac.PlatformPermissions;
import com.breezystall.platform.tenant.dto.req.CreateTenantRequest;
import com.breezystall.platform.tenant.dto.req.UpdateTenantRequest;
import com.breezystall.platform.tenant.dto.res.MigrationCatalogEntry;
import com.breezystall.platform.tenant.dto.res.TenantCreatedResponse;
import com.breezystall.platform.tenant.dto.res.TenantMigrationResponse;
import com.breezystall.platform.tenant.dto.res.TenantResponse;
import com.breezystall.platform.tenant.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
    @Audit(
            action = "CREATE",
            resource = "TENANT",
            description = "Create a tenant",
            entityId = "#result.id()"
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


    @RequirePermission(PlatformPermissions.TENANT_MIGRATION_READ)
    @Operation(
            summary = "list tenant migration catalog",
            description = "returns the tenant schema migrations defined on the classpath, without per-database state."
    )
    @GetMapping("/migrations")
    public List<MigrationCatalogEntry> migrationCatalog() {

        return tenantService.getMigrationCatalog();
    }


    @RequirePermission(PlatformPermissions.TENANT_MIGRATION_READ)
    @Operation(
            summary = "list tenant database migrations",
            description = "returns the Flyway migrations of the tenant database with their applied state."
    )
    @GetMapping("/{id}/migrations")
    public List<TenantMigrationResponse> migrations(
            @PathVariable UUID id
    ) {

        return tenantService.getMigrations(id);
    }


    @RequirePermission(PlatformPermissions.TENANT_UPDATE)
    @Operation(
            summary = "update a tenant",
            description = "updates tenant information."
    )
    @Audit(
            action = "UPDATE",
            resource = "TENANT",
            description = "Update a tenant",
            entityId = "#result.id"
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
    @Audit(
            action = "SUSPEND",
            resource = "TENANT",
            description = "Suspend a tenant",
            entityId = "#id"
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
    @Audit(
            action = "MIGRATE",
            resource = "TENANT",
            description = "Migrate tenant database",
            entityId = "#result.id"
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
    @Audit(
            action = "UNSUSPEND",
            resource = "TENANT",
            description = "Unsuspend a tenant",
            entityId = "#id"
    )
    @PatchMapping("/{id}/unsuspend")
    public void unsuspend(
            @PathVariable UUID id
    ) {

        tenantService.unsuspend(id);
    }
}