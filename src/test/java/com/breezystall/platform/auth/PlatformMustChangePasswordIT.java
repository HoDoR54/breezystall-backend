package com.breezystall.platform.auth;

import com.breezystall.AbstractPostgresIT;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * First-login password reset enforcement for platform users: accounts created
 * through {@code POST /platform/users} get {@code mustChangePassword}, their
 * tokens are rejected with 401 on every non-auth endpoint, and
 * {@code POST /platform/auth/change-password} is the way through.
 */
class PlatformMustChangePasswordIT extends AbstractPostgresIT {

    @Test
    void adminCreatedUser_blockedUntilPasswordChanged() {
        String adminToken = platformAccessToken();
        String suffix = uniqueSuffix();

        // A permission-less role so the post-change request proves the flag
        // is gone (403 from RBAC, not 401 from the JWT filter).
        JsonNode role = exchange(
                HttpMethod.POST, "/api/v1/platform/roles",
                Map.of(
                        "name", "No Access " + suffix,
                        "description", "Role without permissions",
                        "system", false,
                        "active", true,
                        "permissionIds", List.of()
                ),
                adminToken
        ).getBody().get("data");

        String email = "new-admin-" + suffix + "@example.com";
        JsonNode created = postForData(
                "/api/v1/platform/users",
                Map.of(
                        "firstName", "New",
                        "lastName", "Admin",
                        "email", email,
                        "password", "it-temp-password-1",
                        "roleId", role.get("id").asText()
                ),
                adminToken
        );
        assertThat(created.get("mustChangePassword").asBoolean()).isTrue();

        // ---- login flags the account --------------------------------------
        JsonNode login = postForData(
                "/api/v1/platform/auth/login",
                Map.of("email", email, "password", "it-temp-password-1"),
                null
        );
        assertThat(login.get("user").get("mustChangePassword").asBoolean()).isTrue();
        String tempToken = login.get("accessToken").asText();

        // ---- non-auth endpoints are closed --------------------------------
        ResponseEntity<JsonNode> users = exchange(
                HttpMethod.GET, "/api/v1/platform/users?page=0&size=10", null, tempToken);
        assertThat(users.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<JsonNode> me = exchange(
                HttpMethod.GET, "/api/v1/platform/auth/me", null, tempToken);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody().get("data").get("mustChangePassword").asBoolean())
                .isTrue();

        // ---- change password ----------------------------------------------
        ResponseEntity<JsonNode> changed = exchange(
                HttpMethod.POST, "/api/v1/platform/auth/change-password",
                Map.of("currentPassword", "it-temp-password-1", "newPassword", "it-chosen-password-1"),
                tempToken
        );
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // ---- re-login clears the flag --------------------------------------
        JsonNode newLogin = postForData(
                "/api/v1/platform/auth/login",
                Map.of("email", email, "password", "it-chosen-password-1"),
                null
        );
        assertThat(newLogin.get("user").get("mustChangePassword").asBoolean()).isFalse();
        String newToken = newLogin.get("accessToken").asText();

        // RBAC now applies normally: authenticated but permission denied.
        ResponseEntity<JsonNode> usersAfter = exchange(
                HttpMethod.GET, "/api/v1/platform/users?page=0&size=10", null, newToken);
        assertThat(usersAfter.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
