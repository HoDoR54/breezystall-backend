package com.breezystall.platform.dashboard;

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
 * Platform dashboard summary endpoint: response shape and permission checks.
 * Runs against an empty tenant set — tenant creation provisions real
 * databases and is covered by the tenant/billing ITs.
 */
class PlatformDashboardIT extends AbstractPostgresIT {

    private static final String SUMMARY = "/api/v1/platform/dashboard/summary";


    @Test
    void summary_returnsEnvelopeShape() {
        String token = platformAccessToken();

        ResponseEntity<JsonNode> response =
                exchange(HttpMethod.GET, SUMMARY, null, token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode body = response.getBody();
        assertThat(body.get("success").asBoolean()).isTrue();

        JsonNode data = body.get("data");
        JsonNode kpis = data.get("kpis");
        assertThat(kpis.get("activeSubscriptions").isNumber()).isTrue();
        assertThat(kpis.get("pastDueSubscriptions").isNumber()).isTrue();
        assertThat(kpis.get("trialingSubscriptions").isNumber()).isTrue();
        assertThat(kpis.get("activeTenants").isNumber()).isTrue();
        assertThat(kpis.get("suspendedTenants").isNumber()).isTrue();
        assertThat(kpis.get("newTenantsLast30Days").isNumber()).isTrue();
        assertThat(kpis.get("newTenantsPrevious30Days").isNumber()).isTrue();


        assertThat(data.has("subscriptionBreakdown")).isFalse();
        assertThat(data.get("attention").isArray()).isTrue();
        assertThat(data.get("recentTenants").isArray()).isTrue();
        assertThat(data.has("enquiries")).isFalse();
        assertThat(data.has("catalog")).isFalse();
        assertThat(data.has("users")).isFalse();
    }


    @Test
    void summary_requiresPermission() {
        String adminToken = platformAccessToken();

        JsonNode role = exchange(HttpMethod.POST, "/api/v1/platform/roles", Map.of(
                "name", "No Dashboard " + uniqueSuffix(),
                "description", "Role without dashboard permission",
                "system", false,
                "active", true,
                "permissionIds", List.of()
        ), adminToken).getBody().get("data");

        String email = "dashboard-denied-" + uniqueSuffix() + "@example.com";
        postForData("/api/v1/platform/users", Map.of(
                "firstName", "No",
                "lastName", "Dashboard",
                "email", email,
                "password", "password-123",
                "roleId", role.get("id").asText()
        ), adminToken);

        JsonNode login = postForData(
                "/api/v1/platform/auth/login",
                Map.of("email", email, "password", "password-123"),
                null
        );
        String limitedToken = login.get("accessToken").asText();

        ResponseEntity<JsonNode> denied = exchange(
                HttpMethod.GET, SUMMARY, null, limitedToken);
        assertThat(denied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> anonymous = exchange(
                HttpMethod.GET, SUMMARY, null, null);
        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
