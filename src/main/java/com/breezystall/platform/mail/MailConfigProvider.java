package com.breezystall.platform.mail;

import com.breezystall.common.infrastructure.persistence.bootstrap.BootstrapTask;
import com.breezystall.common.infrastructure.security.secret.AppSecretCipher;
import com.breezystall.platform.setting.repository.PlatformSettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * In-memory copy of the SMTP settings. Mail is sent while a tenant context
 * is active (2FA codes, password resets), which routes JPA to the tenant
 * pool — the master-DB settings table is unreachable from there. The cache
 * is therefore loaded at startup and refreshed whenever settings change.
 */
@Slf4j
@Component
@Order(50)
@RequiredArgsConstructor
public class MailConfigProvider implements BootstrapTask {

    private final PlatformSettingRepository settingRepository;
    private final AppSecretCipher secretCipher;

    private volatile MailConfig cached;


    @Override
    public void execute() {
        reload();
    }


    /** Current config, or {@code null} when mail has never been configured. */
    public MailConfig current() {
        return cached;
    }


    /** Re-reads {@code platform_settings}; call after any mail-settings write. */
    public synchronized void reload() {

        try {
            cached = load();
        } catch (Exception e) {
            // Keep the previous config — a transient DB problem must not
            // silently disable mail for every tenant.
            log.error("Failed to reload mail configuration", e);
        }
    }


    private MailConfig load() {

        Optional<String> enabled = value(MailSettingKeys.ENABLED);
        Optional<String> host = value(MailSettingKeys.SMTP_HOST);
        Optional<String> port = value(MailSettingKeys.SMTP_PORT);
        Optional<String> username = value(MailSettingKeys.SMTP_USERNAME);
        Optional<String> password = value(MailSettingKeys.SMTP_PASSWORD);
        Optional<String> from = value(MailSettingKeys.FROM);

        String rawPassword = password.orElse(null);
        String decryptedPassword = null;

        if (rawPassword != null && rawPassword.startsWith("enc:v1:")) {
            decryptedPassword = secretCipher.decrypt(rawPassword);
        } else if (rawPassword != null && !rawPassword.isBlank()) {
            // Pre-encryption plaintext values are honoured but logged once —
            // they should be re-saved through the settings endpoint.
            log.warn("Mail SMTP password is stored in plaintext — re-save it via /platform/settings/mail");
            decryptedPassword = rawPassword;
        }

        MailConfig config = new MailConfig(
                enabled.map(Boolean::parseBoolean).orElse(false),
                host.orElse(null),
                port.map(p -> {
                    try {
                        return Integer.parseInt(p);
                    } catch (NumberFormatException e) {
                        return 587;
                    }
                }).orElse(587),
                username.orElse(null),
                decryptedPassword,
                from.orElse(null)
        );

        log.info(
                "Mail config resolved: enabled={} host={}:{} username={} "
                        + "from={} password={}",
                config.enabled(),
                config.host(),
                config.port(),
                config.username(),
                config.from(),
                AppSecretCipher.fingerprint(config.password())
        );

        return config;
    }


    private Optional<String> value(String key) {

        return settingRepository.findByKey(key)
                .map(s -> s.getValue())
                .filter(v -> !v.isBlank());
    }
}
