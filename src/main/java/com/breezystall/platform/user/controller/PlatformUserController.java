package com.breezystall.platform.user.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.rbac.PlatformPermissions;
import com.breezystall.platform.user.dto.req.CreatePlatformUserRequest;
import com.breezystall.platform.user.dto.req.UpdatePlatformUserRequest;
import com.breezystall.platform.user.dto.res.PlatformUserResponse;
import com.breezystall.platform.user.service.PlatformUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/users")
@RequiredArgsConstructor
@Tag(
        name = "Platform Users",
        description = "Manage platform users"
)
public class PlatformUserController {

    private final PlatformUserService platformUserService;


    @RequirePermission(PlatformPermissions.PLATFORM_USER_CREATE)
    @Operation(
            summary = "create a platform user",
            description = "creates a platform user with the given role and password."
    )
    @Audit(
            action = "CREATE",
            resource = "PLATFORM_USER",
            description = "Create a platform user",
            entityId = "#result.id"
    )
    @PostMapping
    public PlatformUserResponse create(
            @Valid @RequestBody CreatePlatformUserRequest request
    ) {

        return platformUserService.create(request);
    }


    @RequirePermission(PlatformPermissions.PLATFORM_USER_READ)
    @Operation(
            summary = "list platform users",
            description = "returns a paginated list of platform users."
    )
    @GetMapping
    public PageResponseDto<PlatformUserResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return platformUserService.getAll(pageRequest);
    }


    @RequirePermission(PlatformPermissions.PLATFORM_USER_READ)
    @Operation(
            summary = "get a platform user",
            description = "returns a single platform user by id."
    )
    @GetMapping("/{id}")
    public PlatformUserResponse findById(
            @PathVariable UUID id
    ) {

        return platformUserService.getByIdResponse(id);
    }


    @RequirePermission(PlatformPermissions.PLATFORM_USER_UPDATE)
    @Operation(
            summary = "update a platform user",
            description = "updates platform user information including role and enabled flag."
    )
    @Audit(
            action = "UPDATE",
            resource = "PLATFORM_USER",
            description = "Update a platform user",
            entityId = "#result.id"
    )
    @PutMapping("/{id}")
    public PlatformUserResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePlatformUserRequest request
    ) {

        return platformUserService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.PLATFORM_USER_SUSPEND)
    @Operation(
            summary = "suspend a platform user",
            description = "disables a platform user and revokes their refresh tokens."
    )
    @Audit(
            action = "SUSPEND",
            resource = "PLATFORM_USER",
            description = "Suspend a platform user",
            entityId = "#id"
    )
    @PatchMapping("/{id}/suspend")
    public void suspend(
            @PathVariable UUID id
    ) {

        platformUserService.suspend(id);
    }


    @RequirePermission(PlatformPermissions.PLATFORM_USER_DELETE)
    @Operation(
            summary = "delete a platform user",
            description = "permanently deletes a platform user and revokes their refresh tokens."
    )
    @Audit(
            action = "DELETE",
            resource = "PLATFORM_USER",
            description = "Delete a platform user",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id
    ) {

        platformUserService.delete(id);
    }
}
