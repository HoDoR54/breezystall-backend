package com.breezystall.platform.tenant;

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
 * End-to-end tenant lifecycle: platform login → tenant provisioning (DB
 * creation + tenant migrations + ROOT user) → tenant login → tenant-scoped
 * request routed to the tenant database → suspension → reactivation.
 *
 * <p>This is the highest-value IT in the suite: it exercises the routing
 * datasource, per-tenant Flyway migrations, JWT tenant claims, and the
 * master/tenant DB split in one pass — the paths unit tests cannot reach.
 */
class TenantLifecycleIT extends AbstractPostgresIT {

    @Test
    void tenantLifecycle_provisionLoginRouteSuspend() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String contactEmail = "root-" + suffix + "@example.com";
        String databaseName = "tenant_it_" + suffix;

        // ---- provision ----------------------------------------------------
        JsonNode tenant = createTenant(
                "IT Tenant " + suffix, contactEmail, databaseName, platformToken);

        String slug = tenant.get("slug").asText();
        UUID tenantId = UUID.fromString(tenant.get("id").asText());
        assertThat(tenant.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(tenant.get("rootUser").get("email").asText()).isEqualTo(contactEmail);
        String temporaryPassword = tenant.get("rootUser").get("temporaryPassword").asText();
        assertThat(temporaryPassword).isNotBlank();

        // ---- re-migration (idempotent — already-current DB is a no-op) ------
        ResponseEntity<JsonNode> migrate = exchange(
                HttpMethod.POST, "/api/v1/platform/tenants/" + tenantId + "/migrate",
                null, platformToken);
        assertThat(migrate.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(migrate.getBody().get("data").get("status").asText()).isEqualTo("ACTIVE");

        ResponseEntity<JsonNode> migrateMissing = exchange(
                HttpMethod.POST, "/api/v1/platform/tenants/" + UUID.randomUUID() + "/migrate",
                null, platformToken);
        assertThat(migrateMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // ---- migration status + history ------------------------------------
        // The tenant response embeds a migration summary; a freshly migrated
        // database is UP_TO_DATE with nothing behind.
        ResponseEntity<JsonNode> tenantDetail = exchange(
                HttpMethod.GET, "/api/v1/platform/tenants/" + tenantId, null, platformToken);
        assertThat(tenantDetail.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode migration = tenantDetail.getBody().get("data").get("migration");
        assertThat(migration.get("state").asText()).isEqualTo("UP_TO_DATE");
        assertThat(migration.get("behindBy").asInt()).isZero();
        assertThat(migration.get("lastMigrationId").asText()).isEqualTo("6");
        assertThat(migration.get("lastMigratedAt").isNull()).isFalse();

        // The migrations endpoint lists every tenant migration as applied.
        ResponseEntity<JsonNode> migrations = exchange(
                HttpMethod.GET, "/api/v1/platform/tenants/" + tenantId + "/migrations",
                null, platformToken);
        assertThat(migrations.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode migrationList = migrations.getBody().get("data");
        assertThat(migrationList).hasSize(6);
        for (JsonNode entry : migrationList) {
            assertThat(entry.get("state").asText()).isEqualTo("SUCCESS");
            assertThat(entry.get("installedOn").isNull()).isFalse();
        }

        ResponseEntity<JsonNode> migrationsMissing = exchange(
                HttpMethod.GET,
                "/api/v1/platform/tenants/" + UUID.randomUUID() + "/migrations",
                null, platformToken);
        assertThat(migrationsMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // The catalog endpoint lists the migration scripts on the classpath —
        // no tenant database involved.
        ResponseEntity<JsonNode> catalog = exchange(
                HttpMethod.GET, "/api/v1/platform/tenants/migrations",
                null, platformToken);
        assertThat(catalog.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode catalogList = catalog.getBody().get("data");
        assertThat(catalogList).hasSize(6);
        assertThat(catalogList.get(0).get("version").asText()).isEqualTo("1");
        assertThat(catalogList.get(0).get("script").asText())
                .startsWith("V1__").endsWith(".sql");

        // ---- tenant login (proves tenant DB routing + migrations) ---------
        // The root account starts on a temporary password, so the first-login
        // reset runs before any tenant-scoped endpoint is reachable.
        String newPassword = "it-new-password-" + suffix;
        String tenantToken = tenantAccessTokenAfterPasswordChange(
                slug, contactEmail, temporaryPassword, newPassword);
        assertThat(tenantToken).isNotBlank();

        // Tenant-scoped call must hit the tenant database, where only the
        // ROOT user exists — this fails with `tenant_users does not exist`
        // if routing regresses.
        ResponseEntity<JsonNode> users = exchange(
                HttpMethod.GET, "/api/v1/tenant/users?page=0&size=10", null, tenantToken);
        assertThat(users.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode page = users.getBody();
        assertThat(page.get("success").asBoolean()).isTrue();
        assertThat(page.get("data")).hasSize(1);
        assertThat(page.get("data").get(0).get("email").asText()).isEqualTo(contactEmail);

        // Wrong password is rejected before any token is issued.
        ResponseEntity<JsonNode> badLogin = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", contactEmail, "password", "wrong-password"),
                null);
        assertThat(badLogin.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // ---- suspend --------------------------------------------------------
        ResponseEntity<JsonNode> suspend = exchange(
                HttpMethod.PATCH, "/api/v1/platform/tenants/" + tenantId + "/suspend",
                null, platformToken);
        assertThat(suspend.getStatusCode().is2xxSuccessful()).isTrue();

        // Login against a suspended tenant is rejected with TENANT_NOT_ACTIVE.
        ResponseEntity<JsonNode> suspendedLogin = exchange(
                HttpMethod.POST, "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", contactEmail, "password", newPassword),
                null);
        assertThat(suspendedLogin.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(suspendedLogin.getBody().get("errorCode").asText())
                .isEqualTo("TENANT_NOT_ACTIVE");

        // ---- reactivate -----------------------------------------------------
        ResponseEntity<JsonNode> unsuspend = exchange(
                HttpMethod.PATCH, "/api/v1/platform/tenants/" + tenantId + "/unsuspend",
                null, platformToken);
        assertThat(unsuspend.getStatusCode().is2xxSuccessful()).isTrue();

        String newToken = tenantAccessToken(slug, contactEmail, newPassword);
        assertThat(newToken).isNotBlank();
    }

    @Test
    void securityChains_rejectMissingAndInsufficientCredentials() {
        // No token at all -> 401 on a platform endpoint.
        ResponseEntity<JsonNode> anonymous = exchange(
                HttpMethod.GET, "/api/v1/platform/tenants", null, null);
        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // Public endpoint stays reachable.
        ResponseEntity<String> health = restTemplate.getForEntity("/health", String.class);
        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Platform token must not satisfy tenant endpoints either (no tenantId
        // claim -> no tenant context, and platform permissions do not include
        // tenant_user:* -> 403, not data).
        String platformToken = platformAccessToken();
        ResponseEntity<JsonNode> crossScope = exchange(
                HttpMethod.GET, "/api/v1/tenant/users", null, platformToken);
        assertThat(crossScope.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void tenantCreation_duplicateDatabaseName_isRejected() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String databaseName = "tenant_dup_" + suffix;

        createTenant("Dup " + suffix, "a-" + suffix + "@example.com", databaseName, platformToken);

        ResponseEntity<JsonNode> duplicate = exchange(
                HttpMethod.POST, "/api/v1/platform/tenants",
                Map.of(
                        "name", "Dup2 " + suffix,
                        "contactEmail", "b-" + suffix + "@example.com",
                        "databaseName", databaseName
                ),
                platformToken);

        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(duplicate.getBody().get("errorCode").asText())
                .isEqualTo("TENANT_DATABASE_ALREADY_EXISTS");
    }

    @Test
    void tenantCreation_invalidDatabaseName_isRejected() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();

        ResponseEntity<JsonNode> invalid = exchange(
                HttpMethod.POST, "/api/v1/platform/tenants",
                Map.of(
                        "name", "Bad Name " + suffix,
                        "contactEmail", "c-" + suffix + "@example.com",
                        "databaseName", "bad-name-" + suffix
                ),
                platformToken);

        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invalid.getBody().get("errorCode").asText())
                .isEqualTo("VALIDATION_ERROR");
    }
}
