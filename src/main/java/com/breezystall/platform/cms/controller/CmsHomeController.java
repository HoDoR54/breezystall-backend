package com.breezystall.platform.cms.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import com.breezystall.platform.cms.service.CmsHomeService;
import com.breezystall.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/cms")
@RequiredArgsConstructor
@Tag(
        name = "CMS Home",
        description = "Manage the landing page hero content and screenshots"
)
public class CmsHomeController {

    private final CmsHomeService homeService;


    @RequirePermission(PlatformPermissions.CMS_READ)
    @Operation(summary = "get home content", description = "returns the landing page hero content.")
    @GetMapping("/home")
    public CmsHomeResponse get() {
        return homeService.get();
    }


    @RequirePermission(PlatformPermissions.CMS_UPDATE)
    @Operation(
            summary = "update home content",
            description = "upserts the hero copy; optional desktopImage/mobileImage parts "
                    + "replace the stored screenshots (validated aspect ratio, old files deleted)."
    )
    @Audit(
            action = "UPSERT",
            resource = "CMS_HOME",
            description = "Update landing page home content"
    )
    @PutMapping(value = "/home", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CmsHomeResponse upsert(
            @RequestParam String headline,
            @RequestParam(required = false) String headlineAccent,
            @RequestParam(required = false) String subheadline,
            @RequestParam(required = false) MultipartFile desktopImage,
            @RequestParam(required = false) MultipartFile mobileImage,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return homeService.upsert(
                headline,
                headlineAccent,
                subheadline,
                desktopImage,
                mobileImage,
                principal != null ? principal.getUserId() : null
        );
    }
}
