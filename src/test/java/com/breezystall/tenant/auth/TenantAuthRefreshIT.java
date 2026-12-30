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
 * Tenant refresh-token lifecycle: login persists a hashed token in the
 * tenant database, /refresh rotates the pair, reuse of a rotated token is
 * rejected, and /logout revokes.
 */
class TenantAuthRefreshIT extends AbstractPostgresIT {

    @Test
    void refreshToken_rotatesAndLogoutRevokes() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String contactEmail = "root-" + suffix + "@example.com";
        String databaseName = "tenant_rt_" + suffix;

        JsonNode tenant = createTenant(
                "RT Tenant " + suffix, contactEmail, databaseName, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();

        // ---- login ---------------------------------------------------------
        JsonNode login = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", contactEmail, "password", tempPassword),
                null
        );
        String accessToken = login.get("accessToken").asText();
        String refreshToken = login.get("refreshToken").asText();
        assertThat(refreshToken).isNotBlank();

        // Access token works against an authenticated tenant endpoint.
        ResponseEntity<JsonNode> me = exchange(
                HttpMethod.GET, "/api/v1/tenant/auth/me", null, accessToken);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode meData = me.getBody().get("data");
        assertThat(meData.get("email").asText()).isEqualTo(contactEmail);
        assertThat(meData.get("enabled").asBoolean()).isTrue();
        assertThat(meData.get("emailVerified").asBoolean()).isTrue();
        assertThat(meData.get("twoFactorEnabled").asBoolean()).isFalse();
        assertThat(meData.get("twoFactorMethod").isNull()).isTrue();
        // Temporary-password accounts must reset before other endpoints work.
        assertThat(meData.get("mustChangePassword").asBoolean()).isTrue();

        // ---- refresh ---------------------------------------------------------
        JsonNode refreshed = postForData(
                "/api/v1/tenant/auth/refresh",
                Map.of("tenantSlug", slug, "refreshToken", refreshToken),
                null
        );
        String newAccessToken = refreshed.get("accessToken").asText();
        String newRefreshToken = refreshed.get("refreshToken").asText();

        assertThat(newAccessToken).isNotBlank();
        assertThat(newRefreshToken).isNotBlank();
        assertThat(newRefreshToken).isNotEqualTo(refreshToken);

        // New access token is valid.
        ResponseEntity<JsonNode> meAfterRefresh = exchange(
                HttpMethod.GET, "/api/v1/tenant/auth/me", null, newAccessToken);
        assertThat(meAfterRefresh.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Reusing the rotated (revoked) refresh token is rejected.
        ResponseEntity<JsonNode> reuse = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/refresh",
                Map.of("tenantSlug", slug, "refreshToken", refreshToken),
                null);
        assertThat(reuse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(reuse.getBody().get("errorCode").asText())
                .isEqualTo("AUTH_INVALID_REFRESH_TOKEN");

        // ---- logout ------------------------------------------------------------
        ResponseEntity<JsonNode> logout = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/logout",
                Map.of("tenantSlug", slug, "refreshToken", newRefreshToken),
                null);
        assertThat(logout.getStatusCode().is2xxSuccessful()).isTrue();

        // The logged-out refresh token can no longer be exchanged.
        ResponseEntity<JsonNode> afterLogout = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/refresh",
                Map.of("tenantSlug", slug, "refreshToken", newRefreshToken),
                null);
        assertThat(afterLogout.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refreshToken_wrongTenantSlug_isRejected() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String contactEmail = "root-" + suffix + "@example.com";
        String databaseName = "tenant_rw_" + suffix;

        JsonNode tenant = createTenant(
                "RW Tenant " + suffix, contactEmail, databaseName, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();

        JsonNode login = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", contactEmail, "password", tempPassword),
                null
        );
        String refreshToken = login.get("refreshToken").asText();

        // The token exists only in this tenant's database; another slug finds nothing.
        ResponseEntity<JsonNode> wrongTenant = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/refresh",
                Map.of("tenantSlug", "no-such-tenant", "refreshToken", refreshToken),
                null);
        assertThat(wrongTenant.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
