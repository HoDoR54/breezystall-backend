package com.breezystall.platform.billing.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.billing.dto.req.PlanRequest;
import com.breezystall.platform.billing.dto.res.PlanResponse;
import com.breezystall.platform.billing.service.PlanService;
import com.breezystall.platform.rbac.PlatformPermissions;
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

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/plans")
@RequiredArgsConstructor
@Tag(
        name = "Subscription Plans",
        description = "Manage subscription plans, their prices and included features"
)
public class PlanController {

    private final PlanService planService;


    @RequirePermission(PlatformPermissions.PLAN_CREATE)
    @Operation(
            summary = "create a plan",
            description = "creates a plan with prices and included features. The slug is "
                    + "generated from the name when not provided."
    )
    @Audit(
            action = "CREATE",
            resource = "PLAN",
            description = "Create a subscription plan",
            entityId = "#result.id()"
    )
    @PostMapping
    public PlanResponse create(@Valid @RequestBody PlanRequest request) {
        return planService.create(request);
    }


    @RequirePermission(PlatformPermissions.PLAN_READ)
    @Operation(summary = "list plans", description = "returns a paginated list of plans.")
    @GetMapping
    public PageResponseDto<PlanResponse> findAll(@ModelAttribute PageRequestDto pageRequest) {
        return planService.getAll(pageRequest);
    }


    @RequirePermission(PlatformPermissions.PLAN_READ)
    @Operation(summary = "get a plan", description = "returns a plan with prices and features.")
    @GetMapping("/{id}")
    public PlanResponse findById(@PathVariable UUID id) {
        return planService.getById(id);
    }


    @RequirePermission(PlatformPermissions.PLAN_UPDATE)
    @Operation(
            summary = "update a plan",
            description = "replaces a plan's fields; prices and features are fully replaced."
    )
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Update a subscription plan",
            entityId = "#id"
    )
    @PutMapping("/{id}")
    public PlanResponse update(@PathVariable UUID id,
                               @Valid @RequestBody PlanRequest request) {
        return planService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.PLAN_UPDATE)
    @Operation(summary = "activate a plan", description = "marks the plan as active.")
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Activate a subscription plan",
            entityId = "#id"
    )
    @PostMapping("/{id}/activate")
    public PlanResponse activate(@PathVariable UUID id) {
        return planService.activate(id);
    }


    @RequirePermission(PlatformPermissions.PLAN_UPDATE)
    @Operation(summary = "deactivate a plan", description = "marks the plan as inactive.")
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Deactivate a subscription plan",
            entityId = "#id"
    )
    @PostMapping("/{id}/deactivate")
    public PlanResponse deactivate(@PathVariable UUID id) {
        return planService.deactivate(id);
    }


    @RequirePermission(PlatformPermissions.PLAN_UPDATE)
    @Operation(
            summary = "toggle plan recommendation",
            description = "flips the recommended flag. Recommending a plan clears the "
                    + "flag on every other plan."
    )
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Toggle the recommended flag on a subscription plan",
            entityId = "#id"
    )
    @PostMapping("/{id}/toggle-recommended")
    public PlanResponse toggleRecommended(@PathVariable UUID id) {
        return planService.toggleRecommended(id);
    }


    @RequirePermission(PlatformPermissions.PLAN_DELETE)
    @Operation(summary = "delete a plan", description = "deletes a plan not used by any subscription.")
    @Audit(
            action = "DELETE",
            resource = "PLAN",
            description = "Delete a subscription plan",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        planService.delete(id);
    }
}
