package com.breezystall.platform.mail.service.impl;

import com.breezystall.common.infrastructure.security.secret.AppSecretCipher;
import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.platform.mail.MailConfigProvider;
import com.breezystall.platform.mail.MailSettingKeys;
import com.breezystall.platform.mail.dto.req.MailSettingsRequest;
import com.breezystall.platform.mail.dto.res.MailSettingsResponse;
import com.breezystall.platform.setting.entity.PlatformSetting;
import com.breezystall.platform.setting.repository.PlatformSettingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailSettingsServiceImplTest {

    @Mock
    private PlatformSettingRepository settingRepository;

    @Mock
    private AppSecretCipher secretCipher;

    @Mock
    private MailConfigProvider mailConfigProvider;

    @InjectMocks
    private MailSettingsServiceImpl service;

    /** Simulates the platform_settings table for the keys under test. */
    private final Map<String, PlatformSetting> store = new HashMap<>();


    @BeforeEach
    void setUp() {
        lenient().when(settingRepository.findByKey(any()))
                .thenAnswer(inv -> Optional.ofNullable(store.get(inv.getArgument(0))));
        lenient().when(settingRepository.save(any()))
                .thenAnswer(inv -> {
                    PlatformSetting s = inv.getArgument(0);
                    store.put(s.getKey(), s);
                    return s;
                });
    }


    private MailSettingsRequest request() {
        MailSettingsRequest request = new MailSettingsRequest();
        request.setEnabled(true);
        request.setHost("smtp.example.com");
        request.setPort(587);
        request.setUsername("mailer");
        request.setFrom("noreply@example.com");
        return request;
    }


    @Test
    void get_withNoSettings_returnsDefaults() {
        MailSettingsResponse response = service.get();

        assertThat(response.enabled()).isFalse();
        assertThat(response.host()).isNull();
        assertThat(response.passwordConfigured()).isFalse();
    }

    @Test
    void update_enabledWithoutHost_isRejected() {
        MailSettingsRequest request = request();
        request.setHost("  ");

        assertThatThrownBy(() -> service.update(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("SMTP host");

        verify(mailConfigProvider, never()).reload();
    }

    @Test
    void update_enabledWithoutFrom_isRejected() {
        MailSettingsRequest request = request();
        request.setFrom(null);

        assertThatThrownBy(() -> service.update(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Sender address");
    }

    @Test
    void update_withPasswordButNoSecretsKey_isRejected() {
        MailSettingsRequest request = request();
        request.setPassword("smtp-secret");
        when(secretCipher.isConfigured()).thenReturn(false);

        assertThatThrownBy(() -> service.update(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("APP_SECRETS_KEY");
    }

    @Test
    void update_encryptsPasswordAndStoresAllKeys() {
        MailSettingsRequest request = request();
        request.setPassword("smtp-secret");
        when(secretCipher.isConfigured()).thenReturn(true);
        when(secretCipher.encrypt("smtp-secret")).thenReturn("enc:v1:ciphertext");

        service.update(request);

        assertThat(store.get(MailSettingKeys.SMTP_PASSWORD).getValue())
                .isEqualTo("enc:v1:ciphertext");
        assertThat(store.get(MailSettingKeys.ENABLED).getValue()).isEqualTo("true");
        assertThat(store.get(MailSettingKeys.SMTP_HOST).getValue())
                .isEqualTo("smtp.example.com");
        assertThat(store.get(MailSettingKeys.SMTP_PORT).getValue()).isEqualTo("587");
        assertThat(store.get(MailSettingKeys.FROM).getValue())
                .isEqualTo("noreply@example.com");
        verify(mailConfigProvider).reload();

        MailSettingsResponse response = service.get();
        assertThat(response.enabled()).isTrue();
        assertThat(response.passwordConfigured()).isTrue();
        assertThat(response.host()).isEqualTo("smtp.example.com");
    }

    @Test
    void update_blankPassword_keepsStoredPassword() {
        store.put(MailSettingKeys.SMTP_PASSWORD,
                PlatformSetting.builder()
                        .key(MailSettingKeys.SMTP_PASSWORD)
                        .value("enc:v1:existing")
                        .build());

        MailSettingsRequest request = request();
        request.setPassword("  ");

        service.update(request);

        // Password key untouched — no encrypt call, stored value preserved.
        assertThat(store.get(MailSettingKeys.SMTP_PASSWORD).getValue())
                .isEqualTo("enc:v1:existing");
        verify(secretCipher, never()).encrypt(any());
    }

    @Test
    void update_disabledDoesNotRequireHost() {
        MailSettingsRequest request = request();
        request.setEnabled(false);
        request.setHost(null);
        request.setFrom(null);

        service.update(request);

        assertThat(store.get(MailSettingKeys.ENABLED).getValue()).isEqualTo("false");
        verify(mailConfigProvider).reload();
    }
}
