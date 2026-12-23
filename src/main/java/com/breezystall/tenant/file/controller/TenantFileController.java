package com.breezystall.tenant.file.controller;

import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.infrastructure.storage.file.FileUploadContext;
import com.breezystall.common.infrastructure.storage.file.FileUploadResponse;
import com.breezystall.common.infrastructure.storage.file.FileUploadService;
import com.breezystall.common.infrastructure.storage.file.UploadedFile;
import com.breezystall.common.infrastructure.tenant.TenantContextHolder;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.tenant.rbac.TenantPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * Tenant-scoped file uploads. Object keys are namespaced by the tenant resolved
 * from the JWT, so clients cannot choose or infer another tenant's prefix.
 */
@RestController
@RequestMapping(ApiPath.API_V1 + "/tenant/files")
@RequiredArgsConstructor
@Tag(
        name = "Tenant Files",
        description = "Upload files to tenant object storage"
)
public class TenantFileController {

    private final FileUploadService fileUploadService;

    @RequirePermission(TenantPermissions.TENANT_FILE_CREATE)
    @Operation(
            summary = "upload a file",
            description = "uploads a file to private object storage and returns a temporary access URL."
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileUploadResponse upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        UUID tenantId = TenantContextHolder.getTenantId();
        UploadedFile uploaded = fileUploadService.upload(
                file,
                FileUploadContext.tenant(tenantId, principal.getUserId())
        );
        return FileUploadResponse.from(uploaded);
    }
}
