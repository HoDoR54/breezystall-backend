package com.breezystall.tenant.user.controller;

import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.tenant.rbac.TenantPermissions;
import com.breezystall.tenant.user.dto.req.CreateTenantUserRequest;
import com.breezystall.tenant.user.dto.req.UpdateTenantUserRequest;
import com.breezystall.tenant.user.dto.res.TenantUserResponse;
import com.breezystall.tenant.user.service.TenantUserService;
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
 * Tenant-scoped user management. Every route is served by the tenant
 * {@code SecurityFilterChain} and operates on the database of the tenant
 * encoded in the access token, so the tenant is never a request parameter.
 */
@RestController
@RequestMapping(ApiPath.API_V1 + "/tenant/users")
@RequiredArgsConstructor
@Tag(
        name = "Tenant Users",
        description = "Manage users within the authenticated tenant"
)
public class TenantUserController {

    private final TenantUserService tenantUserService;


    @RequirePermission(TenantPermissions.TENANT_USER_CREATE)
    @Operation(
            summary = "create a tenant user",
            description = "creates a new user in the authenticated tenant."
    )
    @PostMapping
    public TenantUserResponse create(
            @Valid @RequestBody CreateTenantUserRequest request
    ) {

        return tenantUserService.create(request);
    }


    @RequirePermission(TenantPermissions.TENANT_USER_READ)
    @Operation(
            summary = "list tenant users",
            description = "returns a paginated list of the authenticated tenant's users."
    )
    @GetMapping
    public PageResponseDto<TenantUserResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return tenantUserService.getAll(pageRequest);
    }


    @RequirePermission(TenantPermissions.TENANT_USER_READ)
    @Operation(
            summary = "get a tenant user",
            description = "returns a single tenant user by id."
    )
    @GetMapping("/{id}")
    public TenantUserResponse findById(
            @PathVariable UUID id
    ) {

        return tenantUserService.getById(id);
    }


    @RequirePermission(TenantPermissions.TENANT_USER_UPDATE)
    @Operation(
            summary = "update a tenant user",
            description = "updates tenant user information."
    )
    @PutMapping("/{id}")
    public TenantUserResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantUserRequest request
    ) {

        return tenantUserService.update(id, request);
    }


    @RequirePermission(TenantPermissions.TENANT_USER_DELETE)
    @Operation(
            summary = "delete a tenant user",
            description = "soft deletes a tenant user; the row is retained but hidden from queries."
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id
    ) {

        tenantUserService.softDelete(id);
    }
}
