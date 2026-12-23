package com.breezystall.platform.cms.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.cms.dto.req.CmsStepRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsStepResponse;
import com.breezystall.platform.cms.service.CmsStepService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/cms/steps")
@RequiredArgsConstructor
@Tag(
        name = "CMS Steps",
        description = "Manage landing page how-it-works steps"
)
public class CmsStepController {

    private final CmsStepService stepService;


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "list steps", description = "returns all how-it-works steps ordered by sort order.")
    @GetMapping
    public List<CmsStepResponse> list() {
        return stepService.list();
    }


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "get a step")
    @GetMapping("/{id}")
    public CmsStepResponse getById(@PathVariable UUID id) {
        return stepService.getById(id);
    }


    @RequirePermission(PlatformPermissions.CMS_CREATE)
    @Operation(summary = "create a step")
    @Audit(
            action = "CREATE",
            resource = "CMS_STEP",
            description = "Create a landing page how-it-works step",
            entityId = "#result.id()"
    )
    @PostMapping
    public CmsStepResponse create(@Valid @RequestBody CmsStepRequest request) {
        return stepService.create(request);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(summary = "update a step")
    @Audit(
            action = "UPDATE",
            resource = "CMS_STEP",
            description = "Update a landing page how-it-works step",
            entityId = "#id"
    )
    @PutMapping("/{id}")
    public CmsStepResponse update(@PathVariable UUID id,
                                  @Valid @RequestBody CmsStepRequest request) {
        return stepService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.CMS_DELETE)
    @Operation(summary = "delete a step")
    @Audit(
            action = "DELETE",
            resource = "CMS_STEP",
            description = "Delete a landing page how-it-works step",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        stepService.delete(id);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(
            summary = "reorder steps",
            description = "sets sort order from the position of each id in the submitted list."
    )
    @Audit(
            action = "REORDER",
            resource = "CMS_STEP",
            description = "Reorder landing page how-it-works steps"
    )
    @PutMapping("/order")
    public List<CmsStepResponse> reorder(@Valid @RequestBody ReorderRequest request) {
        return stepService.reorder(request);
    }
}
