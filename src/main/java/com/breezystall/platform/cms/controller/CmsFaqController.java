package com.breezystall.platform.cms.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.cms.dto.req.CmsFaqRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsFaqResponse;
import com.breezystall.platform.cms.service.CmsFaqService;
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
@RequestMapping(ApiPath.API_V1 + "/platform/cms/faqs")
@RequiredArgsConstructor
@Tag(
        name = "CMS FAQs",
        description = "Manage landing page FAQ entries"
)
public class CmsFaqController {

    private final CmsFaqService faqService;


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "list FAQs", description = "returns all FAQ entries ordered by sort order.")
    @GetMapping
    public List<CmsFaqResponse> list() {
        return faqService.list();
    }


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "get a FAQ entry")
    @GetMapping("/{id}")
    public CmsFaqResponse getById(@PathVariable UUID id) {
        return faqService.getById(id);
    }


    @RequirePermission(PlatformPermissions.CMS_CREATE)
    @Operation(summary = "create a FAQ entry")
    @Audit(
            action = "CREATE",
            resource = "CMS_FAQ",
            description = "Create a landing page FAQ entry",
            entityId = "#result.id()"
    )
    @PostMapping
    public CmsFaqResponse create(@Valid @RequestBody CmsFaqRequest request) {
        return faqService.create(request);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(summary = "update a FAQ entry")
    @Audit(
            action = "UPDATE",
            resource = "CMS_FAQ",
            description = "Update a landing page FAQ entry",
            entityId = "#id"
    )
    @PutMapping("/{id}")
    public CmsFaqResponse update(@PathVariable UUID id,
                                 @Valid @RequestBody CmsFaqRequest request) {
        return faqService.update(id, request);
    }


    @RequirePermission(PlatformPermissions.CMS_DELETE)
    @Operation(summary = "delete a FAQ entry")
    @Audit(
            action = "DELETE",
            resource = "CMS_FAQ",
            description = "Delete a landing page FAQ entry",
            entityId = "#id"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        faqService.delete(id);
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(
            summary = "reorder FAQs",
            description = "sets sort order from the position of each id in the submitted list."
    )
    @Audit(
            action = "REORDER",
            resource = "CMS_FAQ",
            description = "Reorder landing page FAQ entries"
    )
    @PutMapping("/order")
    public List<CmsFaqResponse> reorder(@Valid @RequestBody ReorderRequest request) {
        return faqService.reorder(request);
    }
}
