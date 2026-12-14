package com.supplychain.platform.mail.service.impl;

import com.supplychain.common.infrastructure.audit.Audit;
import com.supplychain.common.infrastructure.security.secret.AppSecretCipher;
import com.supplychain.common.shared.exception.BadRequestException;
import com.supplychain.platform.mail.MailConfigProvider;
import com.supplychain.platform.mail.MailSettingKeys;
import com.supplychain.platform.mail.dto.req.MailSettingsRequest;
import com.supplychain.platform.mail.dto.res.MailSettingsResponse;
import com.supplychain.platform.mail.service.MailSettingsService;
import com.supplychain.platform.setting.entity.PlatformSetting;
import com.supplychain.platform.setting.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MailSettingsServiceImpl implements MailSettingsService {

    private static final int DEFAULT_PORT = 587;

    private final PlatformSettingRepository settingRepository;
    private final AppSecretCipher secretCipher;
    private final MailConfigProvider mailConfigProvider;


    @Override
    @Transactional(readOnly = true)
    public MailSettingsResponse get() {

        return new MailSettingsResponse(
                bool(MailSettingKeys.ENABLED),
                value(MailSettingKeys.SMTP_HOST),
                port(),
                value(MailSettingKeys.SMTP_USERNAME),
                value(MailSettingKeys.FROM),
                settingRepository.findByKey(MailSettingKeys.SMTP_PASSWORD)
                        .map(s -> s.getValue() != null && !s.getValue().isBlank())
                        .orElse(false)
        );
    }


    @Override
    @Transactional
    @Audit(
            action = "UPDATE",
            resource = "PLATFORM_SETTING",
            description = "Update platform mail (SMTP) settings"
    )
    public MailSettingsResponse update(MailSettingsRequest request) {

        boolean enabled = Boolean.TRUE.equals(request.getEnabled());

        if (enabled) {
            if (isBlank(request.getHost())) {
                throw new BadRequestException(
                        "SMTP host is required when mail is enabled",
                        "MAIL_HOST_REQUIRED"
                );
            }
            if (isBlank(request.getFrom())) {
                throw new BadRequestException(
                        "Sender address (from) is required when mail is enabled",
                        "MAIL_FROM_REQUIRED"
                );
            }
        }

        String password = request.getPassword();

        if (password != null && !password.isBlank()) {
            if (!secretCipher.isConfigured()) {
                throw new BadRequestException(
                        "APP_SECRETS_KEY is not configured — cannot store the SMTP password",
                        "MAIL_SECRETS_KEY_MISSING"
                );
            }
            upsert(MailSettingKeys.SMTP_PASSWORD, secretCipher.encrypt(password));
        }

        upsert(MailSettingKeys.ENABLED, String.valueOf(enabled));
        upsert(MailSettingKeys.SMTP_HOST, blankToNull(request.getHost()));
        upsert(MailSettingKeys.SMTP_PORT,
                request.getPort() != null ? String.valueOf(request.getPort()) : String.valueOf(DEFAULT_PORT));
        upsert(MailSettingKeys.SMTP_USERNAME, blankToNull(request.getUsername()));
        upsert(MailSettingKeys.FROM, blankToNull(request.getFrom()));

        mailConfigProvider.reload();

        return get();
    }


    private void upsert(String key, String value) {

        PlatformSetting setting = settingRepository.findByKey(key)
                .orElseGet(() -> PlatformSetting.builder().key(key).build());

        // platform_settings.value is NOT NULL — blank fields are stored as ""
        // and filtered out again on read.
        setting.setValue(value == null ? "" : value);
        settingRepository.save(setting);
    }


    private String value(String key) {
        return settingRepository.findByKey(key)
                .map(PlatformSetting::getValue)
                .filter(v -> !v.isBlank())
                .orElse(null);
    }


    private boolean bool(String key) {
        return Boolean.parseBoolean(value(key));
    }


    private Integer port() {
        String raw = value(MailSettingKeys.SMTP_PORT);
        if (raw == null) {
            return null;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }


    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }


    private static String blankToNull(String s) {
        return isBlank(s) ? null : s;
    }
}
