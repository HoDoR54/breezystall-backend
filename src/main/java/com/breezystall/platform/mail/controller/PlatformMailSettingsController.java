package com.breezystall.platform.mail.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.platform.mail.dto.req.MailSettingsRequest;
import com.breezystall.platform.mail.dto.res.MailSettingsResponse;
import com.breezystall.platform.mail.service.MailSettingsService;
import com.breezystall.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/settings/mail")
@RequiredArgsConstructor
@Tag(
        name = "Mail Settings",
        description = "Platform-wide SMTP configuration for outbound email"
)
public class PlatformMailSettingsController {

    private final MailSettingsService mailSettingsService;


    @RequirePermission(PlatformPermissions.SETTING_READ)
    @Operation(
            summary = "get mail settings",
            description = "returns the SMTP configuration. The password is never "
                    + "returned — only whether one is stored."
    )
    @GetMapping
    public MailSettingsResponse get() {
        return mailSettingsService.get();
    }


    @RequirePermission(PlatformPermissions.SETTING_UPDATE)
    @Operation(
            summary = "update mail settings",
            description = "replaces the SMTP configuration. A blank password keeps "
                    + "the stored one; it is stored AES-256-GCM encrypted using "
                    + "APP_SECRETS_KEY."
    )
    @Audit(
            action = "UPDATE",
            resource = "PLATFORM_SETTING",
            description = "Update platform mail (SMTP) settings"
    )
    @PutMapping
    public MailSettingsResponse update(
            @Valid @RequestBody MailSettingsRequest request
    ) {
        return mailSettingsService.update(request);
    }
}
