package com.breezystall.platform.file.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.infrastructure.storage.file.FileUploadContext;
import com.breezystall.common.infrastructure.storage.file.FileUploadResponse;
import com.breezystall.common.infrastructure.storage.file.FileUploadService;
import com.breezystall.common.infrastructure.storage.file.UploadedFile;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.rbac.PlatformPermissions;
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

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/files")
@RequiredArgsConstructor
@Tag(
        name = "Platform Files",
        description = "Upload files to platform object storage"
)
public class PlatformFileController {

    private final FileUploadService fileUploadService;

    @RequirePermission(PlatformPermissions.FILE_CREATE)
    @Operation(
            summary = "upload a file",
            description = "uploads a file to private object storage and returns a temporary access URL."
    )
    @Audit(
            action = "UPLOAD",
            resource = "FILE",
            description = "Upload a platform file"
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileUploadResponse upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        UploadedFile uploaded = fileUploadService.upload(
                file,
                FileUploadContext.platform(principal.getUserId())
        );
        return FileUploadResponse.from(uploaded);
    }
}
