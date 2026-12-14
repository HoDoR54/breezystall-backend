package com.supplychain.platform.mail.controller;

import com.supplychain.common.infrastructure.security.authorization.RequirePermission;
import com.supplychain.common.shared.web.ApiPath;
import com.supplychain.platform.mail.dto.req.MailSettingsRequest;
import com.supplychain.platform.mail.dto.res.MailSettingsResponse;
import com.supplychain.platform.mail.service.MailSettingsService;
import com.supplychain.platform.rbac.PlatformPermissions;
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
    @PutMapping
    public MailSettingsResponse update(
            @Valid @RequestBody MailSettingsRequest request
    ) {
        return mailSettingsService.update(request);
    }
}
