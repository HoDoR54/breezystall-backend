package com.breezystall.platform.cms.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.cms.dto.req.CmsFeatureRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;
import com.breezystall.platform.cms.service.CmsFeatureService;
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
@RequestMapping(ApiPath.API_V1 + "/platform/cms/features")
@RequiredArgsConstructor
@Tag(
        name = "CMS Features",
        description = "Manage landing page feature cards"
)
public class CmsFeatureController {

    private final CmsFeatureService featureService;


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "list feature cards", description = "returns all feature cards ordered by sort order.")
    @GetMapping
    public List<CmsFeatureResponse> list() {
        return featureService.list();
    }


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "get a feature card")
    @GetMapping("/{id}")
    public CmsFeatureResponse getById(@PathVariable UUID id) {
        return featureService.getById(id);
    }


    @RequirePermission(PlatformPermissions.CMS_CREATE)
    @Operation(summary = "create a feature card")
    @Audit(
            action = "CREATE",
            resource = "CMS_FEATURE",
            description = "Create a landing page feature card",
            entityId = "#result.id()"
    )
    @PostMapping
    public CmsFeatureResponse create(@Valid @RequestBody CmsFeatureRequest request) {
        return featureService.create(request);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(summary = "update a feature card")
    @Audit(
            action = "UPDATE",
            resource = "CMS_FEATURE",
            description = "Update a landing page feature card",
            entityId = "#id"
    )
    @PutMapping("/{id}")
    public CmsFeatureResponse update(@PathVariable UUID id,
                                     @Valid @RequestBody CmsFeatureRequest request) {
        return featureService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.CMS_DELETE)
    @Operation(summary = "delete a feature card")
    @Audit(
            action = "DELETE",
            resource = "CMS_FEATURE",
            description = "Delete a landing page feature card",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        featureService.delete(id);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(
            summary = "reorder feature cards",
            description = "sets sort order from the position of each id in the submitted list."
    )
    @Audit(
            action = "REORDER",
            resource = "CMS_FEATURE",
            description = "Reorder landing page feature cards"
    )
    @PutMapping("/order")
    public List<CmsFeatureResponse> reorder(@Valid @RequestBody ReorderRequest request) {
        return featureService.reorder(request);
    }
}
