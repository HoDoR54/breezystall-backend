package com.breezystall;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for integration tests. Boots the full application against a
 * throwaway Postgres container — never the dev database.
 *
 * <p>Both datasource property sets are wired to the container: master
 * Flyway migrations run on {@code spring.datasource.*}, while tenant
 * databases are created and reached through {@code tenant.datasource.*}
 * (see {@code TenantMigrationRunner} and {@code TenantDataSourceProvider}).
 * Missing either set silently routes tenant queries to the wrong place.
 *
 * <p>{@code BootstrapRunner} seeds RBAC and the super admin on startup, so
 * {@link #platformAccessToken()} works in every IT without extra setup.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractPostgresIT {

    static final String SUPER_ADMIN_EMAIL = "hponetaukyou@gmail.com";
    static final String SUPER_ADMIN_PASSWORD = "it-super-admin-password";

    private static final String JWT_SECRET =
            "it-jwt-secret-with-enough-entropy-for-hs256-signing-0123456789";

    private static final String MASTER_DB = "breezystall_it_master";

    /**
     * One container per test JVM, started eagerly. It must NOT be a
     * {@code @Container} field: that lifecycle is per test class, but the
     * Spring context (and its Hikari pools) is cached across classes — a
     * second class would get a new container on a new port while the cached
     * DataSource still points at the stopped one.
     */
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17")
                    .withDatabaseName(MASTER_DB)
                    .withUsername("postgres")
                    .withPassword("postgres");

    static {
        POSTGRES.start();
        Runtime.getRuntime().addShutdownHook(new Thread(POSTGRES::stop));
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);

        registry.add("tenant.datasource.host", POSTGRES::getHost);
        registry.add("tenant.datasource.port", POSTGRES::getFirstMappedPort);
        registry.add("tenant.datasource.username", POSTGRES::getUsername);
        registry.add("tenant.datasource.password", POSTGRES::getPassword);

        // Values the real .env would supply; set explicitly so tests do not
        // depend on a developer's local env file.
        registry.add("SPRING_APPLICATION_NAME", () -> "breezystall-backend-it");
        registry.add("JWT_SECRET", () -> JWT_SECRET);
        registry.add("APP_SECRETS_KEY", () -> "it-app-secrets-key-0123456789abcdef");
        registry.add("SUPER_ADMIN_PASSWORD", () -> SUPER_ADMIN_PASSWORD);
        registry.add("DB_HOST", POSTGRES::getHost);
        registry.add("DB_PORT", POSTGRES::getFirstMappedPort);
        registry.add("DB_USERNAME", POSTGRES::getUsername);
        registry.add("DB_PASSWORD", POSTGRES::getPassword);
        registry.add("MASTER_DB_NAME", () -> MASTER_DB);
    }

    @Autowired
    protected TestRestTemplate restTemplate;

    // ---------- auth helpers ----------

    /** Logs in as the bootstrapped super admin; returns the access token. */
    protected String platformAccessToken() {
        JsonNode data = postForData(
                "/api/v1/platform/auth/login",
                Map.of("email", SUPER_ADMIN_EMAIL, "password", SUPER_ADMIN_PASSWORD),
                null
        );
        return data.get("accessToken").asText();
    }

    /** Creates a tenant via the platform API; returns the {@code data} node
     *  (carries id, slug, status, rootUser{email,temporaryPassword}, ...). */
    protected JsonNode createTenant(String name, String contactEmail,
                                    String databaseName, String platformToken) {
        ResponseEntity<JsonNode> response = exchange(
                HttpMethod.POST,
                "/api/v1/platform/tenants",
                Map.of(
                        "name", name,
                        "contactEmail", contactEmail,
                        "databaseName", databaseName
                ),
                platformToken
        );
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        JsonNode body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("success").asBoolean()).isTrue();
        return body.get("data");
    }

    /** Logs in against a tenant database; returns the tenant access token. */
    protected String tenantAccessToken(String slug, String email, String password) {
        JsonNode data = postForData(
                "/api/v1/tenant/auth/login",
                Map.of("tenantSlug", slug, "email", email, "password", password),
                null
        );
        return data.get("accessToken").asText();
    }

    /**
     * Admin-created/temporary-password accounts carry {@code mustChangePassword}
     * and cannot call non-auth endpoints until they set a new password. This
     * performs that self-service change (reachable while the flag is set) and
     * returns a fresh access token for the new password.
     */
    protected String tenantAccessTokenAfterPasswordChange(
            String slug, String email, String currentPassword, String newPassword) {
        String tempToken = tenantAccessToken(slug, email, currentPassword);
        ResponseEntity<JsonNode> changed = exchange(
                HttpMethod.POST,
                "/api/v1/tenant/auth/change-password",
                Map.of("currentPassword", currentPassword, "newPassword", newPassword),
                tempToken
        );
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        return tenantAccessToken(slug, email, newPassword);
    }

    /** Platform-side equivalent of {@link #tenantAccessTokenAfterPasswordChange}. */
    protected String platformAccessTokenAfterPasswordChange(
            String email, String currentPassword, String newPassword) {
        String tempToken = postForData(
                "/api/v1/platform/auth/login",
                Map.of("email", email, "password", currentPassword),
                null
        ).get("accessToken").asText();
        ResponseEntity<JsonNode> changed = exchange(
                HttpMethod.POST,
                "/api/v1/platform/auth/change-password",
                Map.of("currentPassword", currentPassword, "newPassword", newPassword),
                tempToken
        );
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        return postForData(
                "/api/v1/platform/auth/login",
                Map.of("email", email, "password", newPassword),
                null
        ).get("accessToken").asText();
    }

    // ---------- HTTP helpers ----------

    /** POSTs and asserts a 2xx enveloped ({@code DataResponseDto}) response;
     *  returns the {@code data} node. */
    protected JsonNode postForData(String path, Object body, String token) {
        ResponseEntity<JsonNode> response = exchange(HttpMethod.POST, path, body, token);
        assertThat(response.getStatusCode().is2xxSuccessful())
                .as("POST %s -> %s", path, response.getStatusCode())
                .isTrue();
        JsonNode envelope = response.getBody();
        assertThat(envelope).isNotNull();
        assertThat(envelope.get("success").asBoolean()).isTrue();
        return envelope.get("data");
    }

    protected ResponseEntity<JsonNode> exchange(HttpMethod method, String path,
                                                Object body, String token) {
        return restTemplate.exchange(path, method, jsonEntity(body, token), JsonNode.class);
    }

    protected HttpEntity<?> jsonEntity(Object body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return new HttpEntity<>(body, headers);
    }

    /** Unique suffix for tenant names/db names so IT classes never collide. */
    protected static String uniqueSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
