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
 * First-login password reset enforcement for tenant users: accounts created
 * with a temporary/admin-issued password get {@code mustChangePassword} in
 * the login payload, every non-auth endpoint rejects their token with 401,
 * and the self-service change-password endpoint is the only way through.
 */
class TenantMustChangePasswordIT extends AbstractPostgresIT {

    @Test
    void temporaryPassword_blocksEndpointsUntilPasswordChanged() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String email = "root-" + suffix + "@example.com";
        JsonNode tenant = createTenant(
                "Forced Reset Tenant " + suffix, email,
                "tenant_fcp_" + suffix, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();

        // ---- login flags the account --------------------------------------
        JsonNode login = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", tempPassword),
                null
        );
        assertThat(login.get("user").get("mustChangePassword").asBoolean()).isTrue();
        String tempToken = login.get("accessToken").asText();

        // ---- non-auth endpoints are closed --------------------------------
        ResponseEntity<JsonNode> users = exchange(
                HttpMethod.GET, "/api/v1/tenant/users?page=0&size=10", null, tempToken);
        assertThat(users.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // /me and change-password stay reachable — that is the escape hatch.
        ResponseEntity<JsonNode> me = exchange(
                HttpMethod.GET, "/api/v1/tenant/auth/me", null, tempToken);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody().get("data").get("mustChangePassword").asBoolean())
                .isTrue();

        // ---- change password ----------------------------------------------
        ResponseEntity<JsonNode> changed = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/change-password",
                Map.of("currentPassword", tempPassword, "newPassword", "it-chosen-password-1"),
                tempToken
        );
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // ---- re-login clears the flag --------------------------------------
        JsonNode newLogin = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", "it-chosen-password-1"),
                null
        );
        assertThat(newLogin.get("user").get("mustChangePassword").asBoolean()).isFalse();
        String newToken = newLogin.get("accessToken").asText();

        ResponseEntity<JsonNode> usersAfter = exchange(
                HttpMethod.GET, "/api/v1/tenant/users?page=0&size=10", null, newToken);
        assertThat(usersAfter.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
