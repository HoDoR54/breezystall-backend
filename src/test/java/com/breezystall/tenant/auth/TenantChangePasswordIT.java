package com.breezystall.tenant.auth;

import com.breezystall.AbstractPostgresIT;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Self-service password change: requires the current password, updates the
 * credential, and revokes outstanding refresh tokens.
 */
class TenantChangePasswordIT extends AbstractPostgresIT {

    @Test
    void changePassword_updatesCredentialAndRevokesRefreshTokens() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String email = "root-" + suffix + "@example.com";
        JsonNode tenant = createTenant(
                "Change Password Tenant " + suffix, email,
                "tenant_cp_" + suffix, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();

        JsonNode login = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", tempPassword),
                null
        );
        String accessToken = login.get("accessToken").asText();
        String refreshToken = login.get("refreshToken").asText();
        // Temporary-password accounts are flagged until they pick a new one.
        assertThat(login.get("user").get("mustChangePassword").asBoolean()).isTrue();

        // Reusing the current password as the new one is rejected.
        ResponseEntity<JsonNode> unchanged = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/change-password",
                Map.of("currentPassword", tempPassword, "newPassword", tempPassword),
                accessToken
        );
        assertThat(unchanged.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(unchanged.getBody().get("errorCode").asText())
                .isEqualTo("AUTH_PASSWORD_UNCHANGED");

        // Wrong current password is rejected.
        ResponseEntity<JsonNode> wrongCurrent = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/change-password",
                Map.of("currentPassword", "wrong-password", "newPassword", "new-password-1"),
                accessToken
        );
        assertThat(wrongCurrent.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(wrongCurrent.getBody().get("errorCode").asText())
                .isEqualTo("AUTH_INVALID_CURRENT_PASSWORD");

        // Correct current password succeeds with no content.
        ResponseEntity<JsonNode> changed = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/change-password",
                Map.of("currentPassword", tempPassword, "newPassword", "new-password-1"),
                accessToken
        );
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Old password no longer works; new one does.
        ResponseEntity<JsonNode> oldLogin = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", tempPassword),
                null
        );
        assertThat(oldLogin.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        JsonNode newLogin = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", "new-password-1"),
                null
        );
        assertThat(newLogin.get("accessToken").asText()).isNotBlank();
        assertThat(newLogin.get("user").get("mustChangePassword").asBoolean()).isFalse();

        // Refresh tokens issued before the change are revoked.
        ResponseEntity<JsonNode> staleRefresh = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/refresh",
                Map.of("tenantSlug", slug, "refreshToken", refreshToken),
                null
        );
        assertThat(staleRefresh.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
