package com.breezystall.platform.billing;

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
 * Platform billing endpoints: feature catalog, plan CRUD with nested
 * prices/features, tenant subscription lifecycle, and permission checks.
 */
class PlatformBillingIT extends AbstractPostgresIT {

    private static final String FEATURES = "/api/v1/platform/features";
    private static final String PLANS = "/api/v1/platform/plans";
    private static final String SUBSCRIPTIONS = "/api/v1/platform/subscriptions";


    @Test
    void features_seededCatalogAndCrud() {
        String token = platformAccessToken();

        // V7 seeds the starter catalog.
        JsonNode features = exchange(HttpMethod.GET, FEATURES, null, token)
                .getBody().get("data");
        assertThat(features).isNotEmpty();

        List<String> codes = new java.util.ArrayList<>();
        for (JsonNode f : features) {
            codes.add(f.get("code").asText());
        }
        assertThat(codes).contains(
                "USER_MANAGEMENT", "ROLE_MANAGEMENT", "TWO_FACTOR_AUTH",
                "ANALYTICS", "API_ACCESS");

        // Create.
        JsonNode created = postForData(FEATURES, Map.of(
                "code", "DATA_EXPORT",
                "name", "Data Export",
                "category", "integration",
                "description", "Export tenant data.",
                "active", true
        ), token);
        assertThat(created.get("code").asText()).isEqualTo("DATA_EXPORT");
        String id = created.get("id").asText();

        // Duplicate code -> 409.
        ResponseEntity<JsonNode> duplicate = exchange(
                HttpMethod.POST, FEATURES,
                Map.of("code", "data_export", "name", "Again"), token);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Delete -> 204, then 404.
        ResponseEntity<JsonNode> deleted = exchange(
                HttpMethod.DELETE, FEATURES + "/" + id, null, token);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<JsonNode> gone = exchange(
                HttpMethod.GET, FEATURES + "/" + id, null, token);
        assertThat(gone.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }


    @Test
    void plans_crudWithPricesAndFeatures() {
        String token = platformAccessToken();

        JsonNode feature = exchange(HttpMethod.GET, FEATURES, null, token)
                .getBody().get("data").get(0);
        String featureId = feature.get("id").asText();

        String suffix = uniqueSuffix();
        JsonNode created = postForData(PLANS, Map.of(
                "name", "Growth " + suffix,
                "description", "Growth tier",
                "trialDays", 14,
                "prices", List.of(
                        Map.of("interval", "MONTHLY", "amount", 50000, "currency", "MMK"),
                        Map.of("interval", "YEARLY", "amount", 500000, "currency", "MMK")
                ),
                "features", List.of(
                        Map.of("featureId", featureId, "limitValue", 10)
                )
        ), token);

        assertThat(created.get("slug").asText()).isEqualTo("growth-" + suffix.toLowerCase());
        assertThat(created.get("prices")).hasSize(2);
        assertThat(created.get("features")).hasSize(1);
        assertThat(created.get("features").get(0).get("featureCode").asText())
                .isEqualTo(feature.get("code").asText());
        String id = created.get("id").asText();

        // Slug is generated from the name — a second plan with the same name 409s.
        ResponseEntity<JsonNode> duplicate = exchange(
                HttpMethod.POST, PLANS,
                Map.of("name", "Growth " + suffix,
                        "prices", List.of(
                                Map.of("interval", "MONTHLY", "amount", 1, "currency", "MMK"))),
                token);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Update replaces prices and features.
        JsonNode updated = exchange(HttpMethod.PUT, PLANS + "/" + id, Map.of(
                "name", "Growth Renamed",
                "trialDays", 30,
                "prices", List.of(
                        Map.of("interval", "YEARLY", "amount", 600000, "currency", "MMK")
                ),
                "features", List.of()
        ), token).getBody().get("data");

        assertThat(updated.get("slug").asText()).isEqualTo("growth-renamed");
        assertThat(updated.get("prices")).hasSize(1);
        assertThat(updated.get("prices").get(0).get("interval").asText()).isEqualTo("YEARLY");
        assertThat(updated.get("features")).isEmpty();

        // Delete -> 204.
        ResponseEntity<JsonNode> deleted = exchange(
                HttpMethod.DELETE, PLANS + "/" + id, null, token);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }


    @Test
    void subscriptions_lifecycle() {
        String token = platformAccessToken();
        String suffix = uniqueSuffix();

        JsonNode tenant = createTenant(
                "Sub School " + suffix,
                "sub-" + suffix + "@example.com",
                "sub_tenant_" + suffix,
                token
        );
        String tenantId = tenant.get("id").asText();

        JsonNode feature = exchange(HttpMethod.GET, FEATURES, null, token)
                .getBody().get("data").get(0);

        JsonNode plan = postForData(PLANS, Map.of(
                "name", "Sub Plan " + suffix,
                "trialDays", 14,
                "prices", List.of(
                        Map.of("interval", "MONTHLY", "amount", 50000, "currency", "MMK")
                ),
                "features", List.of(
                        Map.of("featureId", feature.get("id").asText())
                )
        ), token);
        String planId = plan.get("id").asText();

        // Assign -> TRIALING with a trial end.
        JsonNode subscription = postForData(
                "/api/v1/platform/tenants/" + tenantId + "/subscription",
                Map.of("planId", planId, "interval", "MONTHLY"),
                token
        );
        assertThat(subscription.get("status").asText()).isEqualTo("TRIALING");
        assertThat(subscription.get("trialEndsAt").isNull()).isFalse();
        assertThat(subscription.get("tenantSlug").asText()).isEqualTo(tenant.get("slug").asText());
        String subscriptionId = subscription.get("id").asText();

        // A second open subscription -> 409.
        ResponseEntity<JsonNode> duplicate = exchange(
                HttpMethod.POST,
                "/api/v1/platform/tenants/" + tenantId + "/subscription",
                Map.of("planId", planId, "interval", "MONTHLY"),
                token);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Latest subscription lookup.
        JsonNode byTenant = exchange(
                HttpMethod.GET,
                "/api/v1/platform/tenants/" + tenantId + "/subscription",
                null, token).getBody().get("data");
        assertThat(byTenant.get("id").asText()).isEqualTo(subscriptionId);

        // Activate -> billing period is set.
        JsonNode activated = exchange(
                HttpMethod.PUT, SUBSCRIPTIONS + "/" + subscriptionId + "/status",
                Map.of("status", "ACTIVE"), token).getBody().get("data");
        assertThat(activated.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(activated.get("currentPeriodStart").isNull()).isFalse();
        assertThat(activated.get("currentPeriodEnd").isNull()).isFalse();
        assertThat(activated.get("startedAt").isNull()).isFalse();

        // Cancel at period end.
        JsonNode cancelAtEnd = exchange(
                HttpMethod.POST, SUBSCRIPTIONS + "/" + subscriptionId + "/cancel",
                Map.of("immediate", false), token).getBody().get("data");
        assertThat(cancelAtEnd.get("cancelAtPeriodEnd").asBoolean()).isTrue();

        // Immediate cancel -> CANCELED.
        JsonNode cancelled = exchange(
                HttpMethod.POST, SUBSCRIPTIONS + "/" + subscriptionId + "/cancel",
                Map.of("immediate", true), token).getBody().get("data");
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELED");
        assertThat(cancelled.get("endedAt").isNull()).isFalse();

        // Deleting the plan is now blocked (subscription references it) —
        // in-use deletes are BusinessException -> 400 with a *_IN_USE code.
        ResponseEntity<JsonNode> planDelete = exchange(
                HttpMethod.DELETE, PLANS + "/" + planId, null, token);
        assertThat(planDelete.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(planDelete.getBody().get("errorCode").asText())
                .isEqualTo("PLAN_IN_USE");
    }


    @Test
    void billingEndpoints_requirePermission() {
        String adminToken = platformAccessToken();

        // Role with no permissions, then a platform user holding it.
        JsonNode role = exchange(HttpMethod.POST, "/api/v1/platform/roles", Map.of(
                "name", "No Billing " + uniqueSuffix(),
                "description", "Role without billing permissions",
                "system", false,
                "active", true,
                "permissionIds", List.of()
        ), adminToken).getBody().get("data");

        String email = "billing-denied-" + uniqueSuffix() + "@example.com";
        JsonNode user = postForData("/api/v1/platform/users", Map.of(
                "firstName", "No",
                "lastName", "Billing",
                "email", email,
                "password", "password-123",
                "roleId", role.get("id").asText()
        ), adminToken);

        // Admin-created users start on a temporary password — clear the
        // first-login flag before asserting permission denials (a flagged
        // token is rejected with 401 before RBAC even runs).
        String limitedToken = platformAccessTokenAfterPasswordChange(
                email, "password-123", "it-billing-password-" + uniqueSuffix());

        ResponseEntity<JsonNode> denied = exchange(
                HttpMethod.GET, PLANS, null, limitedToken);
        assertThat(denied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> deniedFeatures = exchange(
                HttpMethod.GET, FEATURES, null, limitedToken);
        assertThat(deniedFeatures.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Unauthenticated -> 401.
        ResponseEntity<JsonNode> anonymous = exchange(
                HttpMethod.GET, PLANS, null, null);
        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
