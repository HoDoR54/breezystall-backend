package com.breezystall.platform.mail.bootstrap;

import com.breezystall.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.breezystall.common.infrastructure.security.secret.AppSecretCipher;
import com.breezystall.platform.mail.MailSettingKeys;
import com.breezystall.platform.setting.entity.PlatformSetting;
import com.breezystall.platform.setting.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Seeds the {@code mail.*} platform settings from env vars on first boot.
 * Only absent keys are inserted — values edited later via
 * {@code /platform/settings/mail} are never overwritten. Runs before
 * {@code MailConfigProvider} (order 50) so the in-memory cache picks the
 * seeded values up in the same startup.
 */
@Slf4j
@Component
@Order(5)
@RequiredArgsConstructor
public class MailSettingsBootstrap implements BootstrapTask {

    private final PlatformSettingRepository settingRepository;
    private final AppSecretCipher secretCipher;

    @Value("${MAIL_ENABLED:}")
    private String mailEnabled;

    @Value("${MAIL_SMTP_HOST:}")
    private String smtpHost;

    @Value("${MAIL_SMTP_PORT:}")
    private String smtpPort;

    @Value("${MAIL_SMTP_USERNAME:}")
    private String smtpUsername;

    @Value("${MAIL_SMTP_PASSWORD:}")
    private String smtpPassword;

    @Value("${MAIL_FROM:}")
    private String mailFrom;


    @Override
    public void execute() {

        seed(MailSettingKeys.ENABLED, mailEnabled,
                "Whether outbound email is sent via SMTP (false = log only)");
        seed(MailSettingKeys.SMTP_HOST, smtpHost,
                "SMTP server host");
        seed(MailSettingKeys.SMTP_PORT, smtpPort,
                "SMTP server port");
        seed(MailSettingKeys.SMTP_USERNAME, smtpUsername,
                "SMTP username");
        seed(MailSettingKeys.FROM, mailFrom,
                "Sender address used in outbound email");

        if (isSet(smtpPassword)) {
            seedPassword();
        }
    }


    private void seed(String key, String envValue, String description) {

        if (!isSet(envValue) || settingRepository.existsByKey(key)) {
            return;
        }

        settingRepository.save(
                PlatformSetting.builder()
                        .key(key)
                        .value(envValue.trim())
                        .description(description)
                        .build()
        );

        log.info("Seeded mail setting {}={}", key, envValue.trim());
    }


    private void seedPassword() {

        if (settingRepository.existsByKey(MailSettingKeys.SMTP_PASSWORD)) {
            log.info(
                    "mail.smtp.password already exists — skipping env seed "
                            + "(stored fingerprint: {})",
                    AppSecretCipher.fingerprint(
                            decryptForLog(MailSettingKeys.SMTP_PASSWORD)
                    )
            );
            return;
        }

        if (!secretCipher.isConfigured()) {
            log.warn(
                    "MAIL_SMTP_PASSWORD is set but APP_SECRETS_KEY is not configured — "
                            + "skipping mail.smtp.password seed; set it via /platform/settings/mail later"
            );
            return;
        }

        settingRepository.save(
                PlatformSetting.builder()
                        .key(MailSettingKeys.SMTP_PASSWORD)
                        .value(secretCipher.encrypt(smtpPassword.trim()))
                        .description("SMTP password (AES-256-GCM encrypted)")
                        .build()
        );

        log.info(
                "Seeded mail.smtp.password from MAIL_SMTP_PASSWORD "
                        + "(fingerprint: {})",
                AppSecretCipher.fingerprint(smtpPassword.trim())
        );
    }


    private String decryptForLog(String key) {

        return settingRepository.findByKey(key)
                .map(PlatformSetting::getValue)
                .map(v -> v.startsWith("enc:v1:")
                        ? secretCipher.decrypt(v)
                        : v)
                .orElse(null);
    }


    private static boolean isSet(String value) {
        return value != null && !value.isBlank();
    }
}
