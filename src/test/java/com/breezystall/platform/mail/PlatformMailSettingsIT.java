package com.breezystall.platform.mail;

import com.breezystall.AbstractPostgresIT;
import com.fasterxml.jackson.databind.JsonNode;
import com.breezystall.platform.setting.repository.PlatformSettingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Platform mail-settings endpoint: validation, encrypted password storage,
 * and the never-return-the-password contract.
 */
class PlatformMailSettingsIT extends AbstractPostgresIT {

    private static final String PATH = "/api/v1/platform/settings/mail";

    @Autowired
    private PlatformSettingRepository settingRepository;


    @Test
    void mailSettings_roundTrip_encryptsPasswordAndHidesIt() {
        String token = platformAccessToken();

        // Enabling without host/from is rejected.
        ResponseEntity<JsonNode> missingHost = exchange(
                HttpMethod.PUT, PATH,
                Map.of("enabled", true, "from", "noreply@example.com"),
                token);
        assertThat(missingHost.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        JsonNode saved = postForDataViaPut(
                Map.of(
                        "enabled", true,
                        "host", "smtp.example.com",
                        "port", 587,
                        "username", "mailer",
                        "password", "smtp-secret-123",
                        "from", "noreply@example.com"
                ),
                token
        );

        assertThat(saved.get("enabled").asBoolean()).isTrue();
        assertThat(saved.get("host").asText()).isEqualTo("smtp.example.com");
        assertThat(saved.get("passwordConfigured").asBoolean()).isTrue();
        // The password itself must never appear in the response.
        assertThat(saved.has("password")).isFalse();
        assertThat(saved.toString()).doesNotContain("smtp-secret-123");

        // Stored encrypted in platform_settings.
        String stored = settingRepository
                .findByKey(MailSettingKeys.SMTP_PASSWORD)
                .orElseThrow()
                .getValue();
        assertThat(stored).startsWith("enc:v1:");
        assertThat(stored).doesNotContain("smtp-secret-123");

        // Blank password on update keeps the stored one.
        JsonNode updated = postForDataViaPut(
                Map.of(
                        "enabled", true,
                        "host", "smtp2.example.com",
                        "port", 465,
                        "username", "mailer",
                        "password", "",
                        "from", "noreply@example.com"
                ),
                token
        );
        assertThat(updated.get("host").asText()).isEqualTo("smtp2.example.com");
        assertThat(updated.get("passwordConfigured").asBoolean()).isTrue();
        assertThat(settingRepository
                .findByKey(MailSettingKeys.SMTP_PASSWORD)
                .orElseThrow()
                .getValue()).isEqualTo(stored);
    }


    @Test
    void mailSettings_requiresSettingPermission() {
        // No token → 401; the endpoint is not public.
        ResponseEntity<JsonNode> anonymous = exchange(
                HttpMethod.GET, PATH, null, null);
        assertThat(anonymous.getStatusCode().is4xxClientError()).isTrue();
    }


    private JsonNode postForDataViaPut(Map<String, Object> body, String token) {
        ResponseEntity<JsonNode> response = exchange(
                HttpMethod.PUT, PATH, body, token);
        assertThat(response.getStatusCode().is2xxSuccessful())
                .as("PUT %s -> %s", PATH, response.getStatusCode())
                .isTrue();
        JsonNode envelope = response.getBody();
        assertThat(envelope).isNotNull();
        assertThat(envelope.get("success").asBoolean()).isTrue();
        return envelope.get("data");
    }
}
