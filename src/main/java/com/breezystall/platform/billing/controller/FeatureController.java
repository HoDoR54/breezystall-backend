package com.breezystall.platform.billing.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.billing.dto.req.FeatureRequest;
import com.breezystall.platform.billing.dto.res.FeatureResponse;
import com.breezystall.platform.billing.service.FeatureService;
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
@RequestMapping(ApiPath.API_V1 + "/platform/features")
@RequiredArgsConstructor
@Tag(
        name = "Billing Features",
        description = "Manage the feature catalog used by subscription plans"
)
public class FeatureController {

    private final FeatureService featureService;


    @RequirePermission(PlatformPermissions.FEATURE_CREATE)
    @Operation(summary = "create a feature", description = "adds a feature to the billing catalog.")
    @Audit(
            action = "CREATE",
            resource = "FEATURE",
            description = "Create a billing feature",
            entityId = "#result.id()"
    )
    @PostMapping
    public FeatureResponse create(@Valid @RequestBody FeatureRequest request) {
        return featureService.create(request);
    }


    @RequirePermission(PlatformPermissions.FEATURE_READ)
    @Operation(summary = "list features", description = "returns a paginated list of features.")
    @GetMapping
    public PageResponseDto<FeatureResponse> findAll(@ModelAttribute PageRequestDto pageRequest) {
        return featureService.getAll(pageRequest);
    }


    @RequirePermission(PlatformPermissions.FEATURE_READ)
    @Operation(summary = "get a feature", description = "returns a single feature by id.")
    @GetMapping("/{id}")
    public FeatureResponse findById(@PathVariable UUID id) {
        return featureService.getById(id);
    }


    @RequirePermission(PlatformPermissions.FEATURE_UPDATE)
    @Operation(summary = "update a feature", description = "replaces a feature's fields.")
    @Audit(
            action = "UPDATE",
            resource = "FEATURE",
            description = "Update a billing feature",
            entityId = "#id"
    )
    @PutMapping("/{id}")
    public FeatureResponse update(@PathVariable UUID id,
                                  @Valid @RequestBody FeatureRequest request) {
        return featureService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.FEATURE_DELETE)
    @Operation(summary = "delete a feature", description = "deletes a feature not used by any plan.")
    @Audit(
            action = "DELETE",
            resource = "FEATURE",
            description = "Delete a billing feature",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        featureService.delete(id);
    }
}
