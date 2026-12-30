package com.breezystall.tenant.auth;

import com.breezystall.AbstractPostgresIT;
import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.tenant.auth.service.impl.TenantAuthServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Password reset flow: forgot-password emails a token (always 200, no
 * enumeration), reset-password redeems it, and old credentials/sessions die.
 */
class TenantPasswordResetIT extends AbstractPostgresIT {

    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("token is: ([A-Za-z0-9_-]+)");

    @MockitoBean
    private EmailService emailService;

    @Autowired
    private TenantAuthServiceImpl tenantAuthService;


    @BeforeEach
    void clearEmailCapture() {
        clearInvocations(emailService);
    }


    @Test
    void forgotAndResetPassword_flow() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String email = "root-" + suffix + "@example.com";
        JsonNode tenant = createTenant(
                "Reset Tenant " + suffix, email,
                "tenant_rst_" + suffix, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();

        // Login first so we can prove the refresh token gets revoked.
        JsonNode login = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", tempPassword),
                null
        );
        String refreshToken = login.get("refreshToken").asText();

        // ---- forgot: unknown email still returns success, sends nothing ---
        ResponseEntity<JsonNode> unknown = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/forgot-password",
                Map.of("tenantSlug", slug, "email", "ghost-" + suffix + "@example.com"),
                null);
        assertThat(unknown.getStatusCode().is2xxSuccessful()).isTrue();
        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());

        // ---- forgot: real email gets a token -------------------------------
        ResponseEntity<JsonNode> forgot = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/forgot-password",
                Map.of("tenantSlug", slug, "email", email),
                null);
        assertThat(forgot.getStatusCode().is2xxSuccessful()).isTrue();

        String resetToken = lastEmailedToken(email);
        assertThat(resetToken).isNotBlank();

        // ---- reset -----------------------------------------------------------
        ResponseEntity<JsonNode> reset = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/reset-password",
                Map.of(
                        "tenantSlug", slug,
                        "token", resetToken,
                        "newPassword", "brand-new-password-1"
                ),
                null);
        assertThat(reset.getStatusCode().is2xxSuccessful()).isTrue();

        // Old password no longer works; new one does.
        ResponseEntity<JsonNode> oldLogin = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", tempPassword),
                null);
        assertThat(oldLogin.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        JsonNode newLogin = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", "brand-new-password-1"),
                null
        );
        assertThat(newLogin.get("accessToken").asText()).isNotBlank();
        // A password reset also clears the first-login flag.
        assertThat(newLogin.get("user").get("mustChangePassword").asBoolean()).isFalse();

        // The pre-reset refresh token was revoked.
        ResponseEntity<JsonNode> staleRefresh = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/refresh",
                Map.of("tenantSlug", slug, "refreshToken", refreshToken),
                null);
        assertThat(staleRefresh.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // Token is single-use.
        ResponseEntity<JsonNode> reuse = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/reset-password",
                Map.of(
                        "tenantSlug", slug,
                        "token", resetToken,
                        "newPassword", "another-password-2"
                ),
                null);
        assertThat(reuse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(reuse.getBody().get("errorCode").asText())
                .isEqualTo("AUTH_INVALID_RESET_TOKEN");
    }


    @Test
    void forgotPassword_emailLinkIncludesTenantSlugAndToken() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String email = "root-" + suffix + "@example.com";
        JsonNode tenant = createTenant(
                "Reset Link Tenant " + suffix, email,
                "tenant_rsl_" + suffix, platformToken);
        String slug = tenant.get("slug").asText();

        Object previousFrontendUrl = ReflectionTestUtils.getField(
                tenantAuthService, "frontendUrl");
        ReflectionTestUtils.setField(
                tenantAuthService, "frontendUrl", "https://app.example.com");

        try {
            ResponseEntity<JsonNode> forgot = exchange(
                    HttpMethod.POST, "/api/v1/tenant/auth/forgot-password",
                    Map.of("tenantSlug", slug, "email", email),
                    null);
            assertThat(forgot.getStatusCode().is2xxSuccessful()).isTrue();

            ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
            verify(emailService, atLeastOnce()).sendEmail(
                    eq(email), eq("Password reset"), bodyCaptor.capture());

            String latest = bodyCaptor.getAllValues()
                    .get(bodyCaptor.getAllValues().size() - 1);
            assertThat(latest)
                    .contains("/reset-password?tenantSlug=" + slug + "&token=");

            Matcher tokenMatcher = Pattern
                    .compile("token=([A-Za-z0-9_-]+)")
                    .matcher(latest);
            assertThat(tokenMatcher.find())
                    .as("reset link contains a token").isTrue();
            assertThat(tokenMatcher.group(1)).isNotBlank();
        } finally {
            ReflectionTestUtils.setField(
                    tenantAuthService, "frontendUrl", previousFrontendUrl);
        }
    }


    @Test
    void resetPassword_invalidToken_isRejected() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String email = "root-" + suffix + "@example.com";
        JsonNode tenant = createTenant(
                "Reset2 Tenant " + suffix, email,
                "tenant_rs2_" + suffix, platformToken);

        ResponseEntity<JsonNode> reset = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/reset-password",
                Map.of(
                        "tenantSlug", tenant.get("slug").asText(),
                        "token", "bogus-token",
                        "newPassword", "brand-new-password-1"
                ),
                null);

        assertThat(reset.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }


    /** Extracts the token from the most recent password-reset email. */
    private String lastEmailedToken(String email) {
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendEmail(
                eq(email), eq("Password reset"), bodyCaptor.capture());

        String latest = bodyCaptor.getAllValues()
                .get(bodyCaptor.getAllValues().size() - 1);
        Matcher matcher = TOKEN_PATTERN.matcher(latest);
        assertThat(matcher.find()).as("email body contains a reset token").isTrue();
        return matcher.group(1);
    }
}
