package com.breezystall.tenant.user;

import com.breezystall.AbstractPostgresIT;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Covers the tenant user lifecycle against a real tenant database, focused on
 * the soft-delete contract: a deleted row still occupies the unique email
 * index, so re-creating the same email must surface a 409 — not a 500 — and
 * the deleted row must read as 404.
 */
class TenantUserSoftDeleteIT extends AbstractPostgresIT {

    @Test
    void softDeletedUser_emailStaysTaken_andReadsAsNotFound() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String contactEmail = "root-" + suffix + "@example.com";
        String databaseName = "tenant_sd_" + suffix;

        JsonNode tenant = createTenant(
                "SD Tenant " + suffix, contactEmail, databaseName, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();

        String tenantToken = tenantAccessTokenAfterPasswordChange(
                slug, contactEmail, tempPassword, "it-sd-password-" + suffix);

        // The ROOT user's role id is the only role that exists in a fresh
        // tenant DB (role management endpoints do not exist yet).
        ResponseEntity<JsonNode> usersPage = exchange(
                HttpMethod.GET, "/api/v1/tenant/users?page=0&size=10", null, tenantToken);
        assertThat(usersPage.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode rootUser = usersPage.getBody().get("data").get(0);
        UUID roleId = UUID.fromString(rootUser.get("role").get("id").asText());

        // ---- create ---------------------------------------------------------
        String newEmail = "member-" + suffix + "@example.com";
        JsonNode created = postForData(
                "/api/v1/tenant/users",
                Map.of(
                        "firstName", "Test",
                        "lastName", "Member",
                        "email", newEmail,
                        "password", "password123",
                        "roleId", roleId.toString()
                ),
                tenantToken
        );
        UUID userId = UUID.fromString(created.get("id").asText());
        assertThat(created.get("email").asText()).isEqualTo(newEmail);

        // Duplicate email while active -> 409.
        ResponseEntity<JsonNode> activeDuplicate = exchange(
                HttpMethod.POST, "/api/v1/tenant/users",
                Map.of(
                        "firstName", "Test",
                        "lastName", "Member",
                        "email", newEmail,
                        "password", "password123",
                        "roleId", roleId.toString()
                ),
                tenantToken);
        assertThat(activeDuplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // ---- soft delete ------------------------------------------------------
        ResponseEntity<JsonNode> deleted = exchange(
                HttpMethod.DELETE, "/api/v1/tenant/users/" + userId, null, tenantToken);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Deleted row reads as 404.
        ResponseEntity<JsonNode> gone = exchange(
                HttpMethod.GET, "/api/v1/tenant/users/" + userId, null, tenantToken);
        assertThat(gone.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(gone.getBody().get("errorCode").asText())
                .isEqualTo("TENANT_USER_NOT_FOUND");

        // Re-creating the same email must be a clean 409, not a 500 from the
        // still-occupied unique index.
        ResponseEntity<JsonNode> deletedDuplicate = exchange(
                HttpMethod.POST, "/api/v1/tenant/users",
                Map.of(
                        "firstName", "Test",
                        "lastName", "Member",
                        "email", newEmail,
                        "password", "password123",
                        "roleId", roleId.toString()
                ),
                tenantToken);
        assertThat(deletedDuplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(deletedDuplicate.getBody().get("errorCode").asText())
                .isEqualTo("TENANT_USER_EMAIL_ALREADY_EXISTS");
    }
}
