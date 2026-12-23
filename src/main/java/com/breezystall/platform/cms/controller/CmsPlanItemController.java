package com.breezystall.platform.cms.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.cms.dto.req.CmsPlanItemRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsPlanItemResponse;
import com.breezystall.platform.cms.service.CmsPlanItemService;
import com.breezystall.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/cms/plan-items")
@RequiredArgsConstructor
@Tag(
        name = "CMS Plan Items",
        description = "Manage the website bullets shown for each subscription plan"
)
public class CmsPlanItemController {

    private final CmsPlanItemService planItemService;


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(
            summary = "list plan website bullets",
            description = "returns the CMS bullets for a plan, ordered by sort order."
    )
    @GetMapping
    public List<CmsPlanItemResponse> listByPlan(@RequestParam UUID planId) {
        return planItemService.listByPlan(planId);
    }


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "get a plan website bullet")
    @GetMapping("/{id}")
    public CmsPlanItemResponse getById(@PathVariable UUID id) {
        return planItemService.getById(id);
    }


    @RequirePermission(PlatformPermissions.CMS_CREATE)
    @Operation(
            summary = "add a plan website bullet",
            description = "links a plan feature to public-facing copy; the (planId, featureId) "
                    + "pair must exist in plan_features and be unique per plan."
    )
    @Audit(
            action = "CREATE",
            resource = "CMS_PLAN_ITEM",
            description = "Add a website bullet to a plan",
            entityId = "#result.id()"
    )
    @PostMapping
    public CmsPlanItemResponse create(@Valid @RequestBody CmsPlanItemRequest request) {
        return planItemService.create(request);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(summary = "update a plan website bullet", description = "planId/featureId are immutable.")
    @Audit(
            action = "UPDATE",
            resource = "CMS_PLAN_ITEM",
            description = "Update a plan website bullet",
            entityId = "#id"
    )
    @PutMapping("/{id}")
    public CmsPlanItemResponse update(@PathVariable UUID id,
                                      @Valid @RequestBody CmsPlanItemRequest request) {
        return planItemService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.CMS_DELETE)
    @Operation(summary = "remove a plan website bullet")
    @Audit(
            action = "DELETE",
            resource = "CMS_PLAN_ITEM",
            description = "Remove a plan website bullet",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        planItemService.delete(id);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(
            summary = "reorder plan website bullets",
            description = "sets sort order from the position of each id in the submitted list."
    )
    @Audit(
            action = "REORDER",
            resource = "CMS_PLAN_ITEM",
            description = "Reorder plan website bullets"
    )
    @PutMapping("/order")
    public List<CmsPlanItemResponse> reorder(@Valid @RequestBody ReorderRequest request) {
        return planItemService.reorder(request);
    }
}
