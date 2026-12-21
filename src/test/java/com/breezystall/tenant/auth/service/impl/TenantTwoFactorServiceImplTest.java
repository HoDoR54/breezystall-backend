package com.breezystall.tenant.auth.service.impl;

import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.common.infrastructure.security.authentication.UserPrincipal;
import com.breezystall.common.infrastructure.security.jwt.JwtProperties;
import com.breezystall.common.infrastructure.security.totp.TotpService;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.UnauthorizedException;
import com.breezystall.common.shared.type.UserType;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorDisableRequest;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorSetupRequest;
import com.breezystall.tenant.auth.dto.req.TenantTwoFactorVerifyRequest;
import com.breezystall.tenant.auth.dto.res.TenantTwoFactorSetupResponse;
import com.breezystall.tenant.auth.service.TenantTwoFactorCodeService;
import com.breezystall.tenant.user.entity.TenantUser;
import com.breezystall.tenant.user.enums.TwoFactorMethod;
import com.breezystall.tenant.user.repository.TenantUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantTwoFactorServiceImplTest {

    @Mock
    private TenantUserRepository tenantUserRepository;

    @Mock
    private TenantTwoFactorCodeService twoFactorCodeService;

    @Mock
    private TotpService totpService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @Mock
    private JwtProperties jwtProperties;

    @InjectMocks
    private TenantTwoFactorServiceImpl service;

    private UserPrincipal principal;
    private TenantUser user;


    @BeforeEach
    void setUp() {
        principal = UserPrincipal.builder()
                .userId(UUID.randomUUID())
                .roleId(UUID.randomUUID())
                .email("user@example.com")
                .type(UserType.TENANT)
                .enabled(true)
                .permissions(Set.of())
                .build();

        user = new TenantUser();
        user.setId(principal.getUserId());
        user.setEmail("user@example.com");
        user.setTwoFactorEnabled(false);

        when(tenantUserRepository.findById(principal.getUserId()))
                .thenReturn(Optional.of(user));
    }


    private TenantTwoFactorSetupRequest setupRequest(TwoFactorMethod type) {
        TenantTwoFactorSetupRequest request = new TenantTwoFactorSetupRequest();
        request.setType(type);
        return request;
    }


    private TenantTwoFactorVerifyRequest verifyRequest(String code) {
        TenantTwoFactorVerifyRequest request = new TenantTwoFactorVerifyRequest();
        request.setCode(code);
        return request;
    }


    // ---------- setup ----------

    @Test
    void setup_googleAuthenticator_returnsSecretAndUri() {
        when(totpService.generateSecret()).thenReturn("BASE32SECRET");
        when(totpService.generateOtpAuthUri(
                eq("BASE32SECRET"), eq("user@example.com"), anyString()))
                .thenReturn("otpauth://totp/...");
        when(jwtProperties.getIssuer()).thenReturn("issuer");

        TenantTwoFactorSetupResponse response = service.setup(
                principal, setupRequest(TwoFactorMethod.GOOGLE_AUTHENTICATOR));

        assertThat(response.secret()).isEqualTo("BASE32SECRET");
        assertThat(response.otpAuthUri()).isEqualTo("otpauth://totp/...");
        assertThat(user.getTwoFactorMethod())
                .isEqualTo(TwoFactorMethod.GOOGLE_AUTHENTICATOR);
        assertThat(user.getTotpSecret()).isEqualTo("BASE32SECRET");
        assertThat(user.isTwoFactorEnabled()).isFalse();
        verify(tenantUserRepository).save(user);
    }

    @Test
    void setup_email_setsPendingMethodWithoutSecret() {
        user.setTotpSecret("OLDSECRET");

        TenantTwoFactorSetupResponse response = service.setup(
                principal, setupRequest(TwoFactorMethod.EMAIL));

        assertThat(response).isNull();
        assertThat(user.getTwoFactorMethod()).isEqualTo(TwoFactorMethod.EMAIL);
        assertThat(user.getTotpSecret()).isNull();
        verify(tenantUserRepository).save(user);
    }

    @Test
    void setup_whenAlreadyEnabled_isRejected() {
        user.setTwoFactorEnabled(true);
        user.setTwoFactorMethod(TwoFactorMethod.EMAIL);

        assertThatThrownBy(() -> service.setup(
                principal, setupRequest(TwoFactorMethod.GOOGLE_AUTHENTICATOR)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already enabled");

        verify(tenantUserRepository, never()).save(any());
    }

    // ---------- requestCode ----------

    @Test
    void requestCode_email_sendsCode() {
        user.setTwoFactorMethod(TwoFactorMethod.EMAIL);
        when(twoFactorCodeService.createForUser(user)).thenReturn("123456");

        service.requestCode(principal);

        verify(twoFactorCodeService).createForUser(user);
        verify(emailService).sendEmail(
                eq("user@example.com"), anyString(), anyString());
    }

    @Test
    void requestCode_googleAuthenticator_isRejected() {
        user.setTwoFactorMethod(TwoFactorMethod.GOOGLE_AUTHENTICATOR);

        assertThatThrownBy(() -> service.requestCode(principal))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("EMAIL channel");

        verify(twoFactorCodeService, never()).createForUser(any());
    }

    // ---------- verify ----------

    @Test
    void verify_email_enablesTwoFactor() {
        user.setTwoFactorMethod(TwoFactorMethod.EMAIL);

        service.verify(principal, verifyRequest("123456"));

        verify(twoFactorCodeService).verify(user, "123456");
        assertThat(user.isTwoFactorEnabled()).isTrue();
        verify(tenantUserRepository).save(user);
    }

    @Test
    void verify_googleAuthenticator_enablesOnValidCode() {
        user.setTwoFactorMethod(TwoFactorMethod.GOOGLE_AUTHENTICATOR);
        user.setTotpSecret("BASE32SECRET");
        when(totpService.verify("BASE32SECRET", "654321")).thenReturn(true);

        service.verify(principal, verifyRequest("654321"));

        assertThat(user.isTwoFactorEnabled()).isTrue();
    }

    @Test
    void verify_googleAuthenticator_rejectsInvalidCode() {
        user.setTwoFactorMethod(TwoFactorMethod.GOOGLE_AUTHENTICATOR);
        user.setTotpSecret("BASE32SECRET");
        when(totpService.verify("BASE32SECRET", "000000")).thenReturn(false);

        assertThatThrownBy(() -> service.verify(principal, verifyRequest("000000")))
                .isInstanceOf(UnauthorizedException.class);

        assertThat(user.isTwoFactorEnabled()).isFalse();
        verify(tenantUserRepository, never()).save(any());
    }

    @Test
    void verify_withoutPendingSetup_isRejected() {
        // twoFactorMethod is null — no /setup call happened.
        assertThatThrownBy(() -> service.verify(principal, verifyRequest("123456")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("setup");
    }

    @Test
    void verify_whenAlreadyEnabled_isRejected() {
        user.setTwoFactorEnabled(true);
        user.setTwoFactorMethod(TwoFactorMethod.EMAIL);

        assertThatThrownBy(() -> service.verify(principal, verifyRequest("123456")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already enabled");
    }

    // ---------- disable ----------

    private TenantTwoFactorDisableRequest disableRequest(String password) {
        TenantTwoFactorDisableRequest request = new TenantTwoFactorDisableRequest();
        request.setPassword(password);
        return request;
    }

    @Test
    void disable_withCorrectPassword_clearsTwoFactor() {
        user.setTwoFactorEnabled(true);
        user.setTwoFactorMethod(TwoFactorMethod.EMAIL);
        when(passwordEncoder.matches("pw", user.getPasswordHash())).thenReturn(true);

        service.disable(principal, disableRequest("pw"));

        assertThat(user.isTwoFactorEnabled()).isFalse();
        assertThat(user.getTwoFactorMethod()).isNull();
        assertThat(user.getTotpSecret()).isNull();
        verify(tenantUserRepository).save(user);
    }

    @Test
    void disable_withWrongPassword_isRejected() {
        user.setTwoFactorEnabled(true);
        user.setTwoFactorMethod(TwoFactorMethod.EMAIL);
        when(passwordEncoder.matches("bad", user.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> service.disable(principal, disableRequest("bad")))
                .isInstanceOf(UnauthorizedException.class);

        assertThat(user.isTwoFactorEnabled()).isTrue();
        verify(tenantUserRepository, never()).save(any());
    }

    @Test
    void disable_whenNotEnabled_isRejected() {
        assertThatThrownBy(() -> service.disable(principal, disableRequest("pw")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not enabled");
    }
}
