package com.breezystall.tenant.auth;

import com.breezystall.AbstractPostgresIT;
import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.common.infrastructure.security.totp.TotpService;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;

/**
 * End-to-end two-factor flows against real tenant databases: enrollment via
 * setup/request/verify, the unauthenticated login challenge, and disable.
 * {@link EmailService} is mocked so emailed codes can be captured.
 */
class TenantTwoFactorIT extends AbstractPostgresIT {

    private static final Pattern CODE_PATTERN = Pattern.compile("\\b(\\d{6})\\b");

    @MockitoBean
    private EmailService emailService;

    @Autowired
    private TotpService totpService;


    @BeforeEach
    void clearEmailCapture() {
        clearInvocations(emailService);
    }


    // ---------- EMAIL channel ----------

    @Test
    void emailTwoFactor_fullEnrollmentAndLoginChallenge() {
        Fixture f = newTenant();

        // ---- enroll (authenticated) -------------------------------------
        String accessToken = login(f).get("accessToken").asText();

        ResponseEntity<JsonNode> setup = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/setup",
                Map.of("type", "EMAIL"), accessToken);
        assertThat(setup.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<JsonNode> request = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/request",
                Map.of(), accessToken);
        assertThat(request.getStatusCode().is2xxSuccessful()).isTrue();

        String code = lastEmailedCode(f.email());

        ResponseEntity<JsonNode> verify = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/verify",
                Map.of("code", code), accessToken);
        assertThat(verify.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // ---- login now challenges instead of issuing tokens --------------
        JsonNode challenge = login(f);
        assertThat(challenge.get("requiresTwoFactor").asBoolean()).isTrue();
        assertThat(challenge.get("twoFactorToken").asText()).isNotBlank();
        assertThat(challenge.get("accessToken").isNull()).isTrue();
        String twoFactorToken = challenge.get("twoFactorToken").asText();

        // ---- challenge: request sends a fresh code ------------------------
        ResponseEntity<JsonNode> challengeRequest = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/request",
                Map.of("tenantSlug", f.slug(), "twoFactorToken", twoFactorToken),
                null);
        assertThat(challengeRequest.getStatusCode().is2xxSuccessful()).isTrue();

        String challengeCode = lastEmailedCode(f.email());

        // ---- challenge: verify issues the real token pair -----------------
        JsonNode verified = postForData(
                "/api/v1/tenant/auth/two-factor/verify",
                Map.of(
                        "tenantSlug", f.slug(),
                        "twoFactorToken", twoFactorToken,
                        "code", challengeCode
                ),
                null
        );
        assertThat(verified.get("accessToken").asText()).isNotBlank();
        assertThat(verified.get("refreshToken").asText()).isNotBlank();

        ResponseEntity<JsonNode> me = exchange(
                HttpMethod.GET, "/api/v1/tenant/auth/me", null,
                verified.get("accessToken").asText());
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody().get("data").get("email").asText())
                .isEqualTo(f.email());
    }


    // ---------- GOOGLE_AUTHENTICATOR channel ----------

    @Test
    void googleAuthenticatorTwoFactor_enrollsAndVerifiesWithTotp() {
        Fixture f = newTenant();
        String accessToken = login(f).get("accessToken").asText();

        JsonNode setup = postForData(
                "/api/v1/tenant/auth/two-factor/setup",
                Map.of("type", "GOOGLE_AUTHENTICATOR"),
                accessToken
        );
        String secret = setup.get("secret").asText();
        assertThat(setup.get("otpAuthUri").asText()).startsWith("otpauth://totp/");

        ResponseEntity<JsonNode> verify = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/verify",
                Map.of("code", totpService.currentCode(secret)), accessToken);
        assertThat(verify.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Login challenges; TOTP verify completes it — no email involved.
        JsonNode challenge = login(f);
        assertThat(challenge.get("requiresTwoFactor").asBoolean()).isTrue();

        JsonNode verified = postForData(
                "/api/v1/tenant/auth/two-factor/verify",
                Map.of(
                        "tenantSlug", f.slug(),
                        "twoFactorToken", challenge.get("twoFactorToken").asText(),
                        "code", totpService.currentCode(secret)
                ),
                null
        );
        assertThat(verified.get("accessToken").asText()).isNotBlank();
    }


    // ---------- disable + guards ----------

    @Test
    void disable_requiresPassword_andRestoresNormalLogin() {
        Fixture f = newTenant();
        String accessToken = login(f).get("accessToken").asText();

        JsonNode setup = postForData(
                "/api/v1/tenant/auth/two-factor/setup",
                Map.of("type", "GOOGLE_AUTHENTICATOR"),
                accessToken
        );
        String secret = setup.get("secret").asText();

        exchange(HttpMethod.POST, "/api/v1/tenant/auth/two-factor/verify",
                Map.of("code", totpService.currentCode(secret)), accessToken);

        // Wrong password → 401, 2FA stays on.
        ResponseEntity<JsonNode> wrongPw = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/disable",
                Map.of("password", "wrong-password"), accessToken);
        assertThat(wrongPw.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<JsonNode> ok = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/disable",
                Map.of("password", f.password()), accessToken);
        assertThat(ok.getStatusCode().is2xxSuccessful()).isTrue();

        // 2FA off — login issues tokens directly again.
        JsonNode login = login(f);
        assertThat(login.get("accessToken").asText()).isNotBlank();
        assertThat(login.get("requiresTwoFactor").isNull()).isTrue();
    }


    @Test
    void setupWhileEnabled_isRejected() {
        Fixture f = newTenant();
        String accessToken = login(f).get("accessToken").asText();

        JsonNode setup = postForData(
                "/api/v1/tenant/auth/two-factor/setup",
                Map.of("type", "GOOGLE_AUTHENTICATOR"),
                accessToken
        );
        exchange(HttpMethod.POST, "/api/v1/tenant/auth/two-factor/verify",
                Map.of("code", totpService.currentCode(setup.get("secret").asText())),
                accessToken);

        ResponseEntity<JsonNode> second = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/setup",
                Map.of("type", "EMAIL"), accessToken);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(second.getBody().get("errorCode").asText())
                .isEqualTo("AUTH_TWO_FACTOR_ALREADY_ENABLED");
    }


    @Test
    void verifyWithoutSetup_isRejected() {
        Fixture f = newTenant();
        String accessToken = login(f).get("accessToken").asText();

        ResponseEntity<JsonNode> verify = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/verify",
                Map.of("code", "123456"), accessToken);

        assertThat(verify.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(verify.getBody().get("errorCode").asText())
                .isEqualTo("AUTH_TWO_FACTOR_NOT_PENDING");
    }


    @Test
    void challengeVerify_wrongCode_isRejected() {
        Fixture f = newTenant();
        String accessToken = login(f).get("accessToken").asText();

        JsonNode setup = postForData(
                "/api/v1/tenant/auth/two-factor/setup",
                Map.of("type", "GOOGLE_AUTHENTICATOR"),
                accessToken
        );
        String secret = setup.get("secret").asText();
        exchange(HttpMethod.POST, "/api/v1/tenant/auth/two-factor/verify",
                Map.of("code", totpService.currentCode(secret)), accessToken);

        JsonNode challenge = login(f);
        String current = totpService.currentCode(secret);
        // Pick a code that is definitely not the current TOTP.
        String wrong = current.equals("000000") ? "111111" : "000000";

        ResponseEntity<JsonNode> bad = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/two-factor/verify",
                Map.of(
                        "tenantSlug", f.slug(),
                        "twoFactorToken", challenge.get("twoFactorToken").asText(),
                        "code", wrong
                ),
                null);

        assertThat(bad.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(bad.getBody().get("errorCode").asText())
                .isEqualTo("AUTH_INVALID_TWO_FACTOR_CODE");
    }


    // ---------- helpers ----------

    private record Fixture(String slug, String email, String password) {
    }


    private Fixture newTenant() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String email = "root-" + suffix + "@example.com";
        JsonNode tenant = createTenant(
                "2FA Tenant " + suffix, email, "tenant_2fa_" + suffix, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();

        // 2FA endpoints are not reachable while mustChangePassword is set —
        // clear the flag first so every test starts from a normal session.
        String password = "it-2fa-password-" + suffix;
        String tempToken = tenantAccessToken(slug, email, tempPassword);
        ResponseEntity<JsonNode> changed = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/change-password",
                Map.of("currentPassword", tempPassword, "newPassword", password),
                tempToken);
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        return new Fixture(slug, email, password);
    }


    private JsonNode login(Fixture f) {
        return postForData(
                "/api/v1/tenant/auth/login",
                Map.of(
                        "tenantSlug", f.slug(),
                        "email", f.email(),
                        "password", f.password()
                ),
                null
        );
    }


    /** Extracts the most recent 6-digit code from captured emails. */
    private String lastEmailedCode(String email) {
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendEmail(
                eq(email), anyString(), bodyCaptor.capture());

        List<String> bodies = bodyCaptor.getAllValues();
        String latest = bodies.get(bodies.size() - 1);
        Matcher matcher = CODE_PATTERN.matcher(latest);
        assertThat(matcher.find()).as("email body contains a code").isTrue();
        return matcher.group(1);
    }
}
