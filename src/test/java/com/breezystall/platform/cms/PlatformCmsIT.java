package com.breezystall.platform.cms;

import com.breezystall.AbstractPostgresIT;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Landing page CMS: public read endpoints, admin CRUD + reorder, plan
 * website bullets, and the single-recommended-plan rule.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PlatformCmsIT extends AbstractPostgresIT {

    private static final String PUBLIC = "/api/v1/public";
    private static final String CMS = "/api/v1/platform/cms";
    private static final String PLANS = "/api/v1/platform/plans";
    private static final String FEATURES = "/api/v1/platform/features";


    @Test
    @Order(1)
    void publicEndpoints_servedWithoutAuth() {

        JsonNode home = exchange(HttpMethod.GET, PUBLIC + "/home", null, null)
                .getBody().get("data");
        assertThat(home.get("headline").asText()).isEqualTo("Chat orders,");
        assertThat(home.get("headlineAccent").asText()).isEqualTo("ready to confirm.");
        assertThat(home.get("desktopImageUrl").isNull()).isTrue();

        JsonNode features = exchange(HttpMethod.GET, PUBLIC + "/features", null, null)
                .getBody().get("data");
        assertThat(features).hasSize(6);
        assertThat(features.get(0).get("title").asText())
                .isEqualTo("Orders from every chat");

        JsonNode steps = exchange(HttpMethod.GET, PUBLIC + "/how-it-works", null, null)
                .getBody().get("data");
        assertThat(steps).hasSize(3);

        JsonNode faqs = exchange(HttpMethod.GET, PUBLIC + "/faqs", null, null)
                .getBody().get("data");
        assertThat(faqs).hasSize(6);
        assertThat(faqs.get(0).get("question").asText())
                .isEqualTo("Do customers need to install anything?");

        // Plans may exist from other IT classes sharing the context — just
        // assert the endpoint returns an array.
        JsonNode plans = exchange(HttpMethod.GET, PUBLIC + "/plans", null, null)
                .getBody().get("data");
        assertThat(plans.isArray()).isTrue();

        // Non-GET on a public path is denied.
        ResponseEntity<JsonNode> post = exchange(
                HttpMethod.POST, PUBLIC + "/features",
                Map.of("title", "x"), null);
        assertThat(post.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }


    @Test
    void featureCards_adminCrudAndReorder() {

        String token = platformAccessToken();

        JsonNode created = exchange(HttpMethod.POST, CMS + "/features",
                Map.of("title", "Card " + uniqueSuffix(), "description", "Desc"), token)
                .getBody().get("data");
        String id = created.get("id").asText();
        assertThat(created.get("sortOrder").asInt()).isGreaterThanOrEqualTo(6);

        // Reorder: put the new card first.
        JsonNode reordered = exchange(HttpMethod.PUT, CMS + "/features/order",
                Map.of("ids", List.of(id)), token).getBody().get("data");
        assertThat(reordered.get(0).get("id").asText()).isEqualTo(id);
        assertThat(reordered.get(0).get("sortOrder").asInt()).isEqualTo(0);

        // Update.
        JsonNode updated = exchange(HttpMethod.PUT, CMS + "/features/" + id,
                Map.of("title", "Renamed", "description", "New desc"), token)
                .getBody().get("data");
        assertThat(updated.get("title").asText()).isEqualTo("Renamed");

        // Delete -> 204, then 404.
        ResponseEntity<JsonNode> deleted = exchange(
                HttpMethod.DELETE, CMS + "/features/" + id, null, token);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<JsonNode> gone = exchange(
                HttpMethod.GET, CMS + "/features/" + id, null, token);
        assertThat(gone.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }


    @Test
    @Order(2)
    void home_upsertText() {

        String token = platformAccessToken();

        // Text-only upsert keeps seeded row, no images required.
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("headline", "Updated headline");
        form.add("subheadline", "Updated sub");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(token);

        ResponseEntity<JsonNode> response = restTemplate.exchange(
                CMS + "/home", HttpMethod.PUT, new HttpEntity<>(form, headers), JsonNode.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        JsonNode data = response.getBody().get("data");
        assertThat(data.get("headline").asText()).isEqualTo("Updated headline");

        // Public read reflects the change immediately.
        JsonNode publicHome = exchange(HttpMethod.GET, PUBLIC + "/home", null, null)
                .getBody().get("data");
        assertThat(publicHome.get("headline").asText()).isEqualTo("Updated headline");
    }


    @Test
    void planItems_linkFeaturesToPublicBullets() {

        String token = platformAccessToken();
        String suffix = uniqueSuffix();

        JsonNode feature = exchange(HttpMethod.GET, FEATURES, null, token)
                .getBody().get("data").get(0);

        JsonNode plan = postForData(PLANS, Map.of(
                "name", "Site Plan " + suffix,
                "description", "For the website",
                "isRecommended", true,
                "sortOrder", 1,
                "prices", List.of(
                        Map.of("interval", "MONTHLY", "amount", 1000, "currency", "MMK")),
                "features", List.of(
                        Map.of("featureId", feature.get("id").asText()))
        ), token);
        String planId = plan.get("id").asText();
        assertThat(plan.get("isRecommended").asBoolean()).isTrue();

        // A second recommended plan steals the flag.
        JsonNode other = postForData(PLANS, Map.of(
                "name", "Other Plan " + suffix,
                "isRecommended", true,
                "prices", List.of(
                        Map.of("interval", "MONTHLY", "amount", 2000, "currency", "MMK"))
        ), token);

        JsonNode firstReloaded = exchange(
                HttpMethod.GET, PLANS + "/" + planId, null, token)
                .getBody().get("data");
        assertThat(firstReloaded.get("isRecommended").asBoolean()).isFalse();
        assertThat(other.get("isRecommended").asBoolean()).isTrue();

        // Add a website bullet for the plan's feature.
        JsonNode item = postForData(CMS + "/plan-items", Map.of(
                "planId", planId,
                "featureId", feature.get("id").asText(),
                "label", "Custom bullet for site",
                "visible", true
        ), token);
        assertThat(item.get("featureCode").asText())
                .isEqualTo(feature.get("code").asText());

        // Public plans endpoint exposes the bullet.
        JsonNode publicPlans = exchange(HttpMethod.GET, PUBLIC + "/plans", null, null)
                .getBody().get("data");
        JsonNode sitePlan = null;
        for (JsonNode p : publicPlans) {
            if (p.get("slug").asText().equals(plan.get("slug").asText())) {
                sitePlan = p;
            }
        }
        assertThat(sitePlan).isNotNull();
        assertThat(sitePlan.get("isRecommended").asBoolean()).isFalse();
        assertThat(sitePlan.get("features").get(0).asText())
                .isEqualTo("Custom bullet for site");

        // Duplicate (planId, featureId) -> 409.
        ResponseEntity<JsonNode> duplicate = exchange(
                HttpMethod.POST, CMS + "/plan-items",
                Map.of(
                        "planId", planId,
                        "featureId", feature.get("id").asText()),
                token);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Item referencing a feature not on the plan -> 404.
        JsonNode catalog = exchange(HttpMethod.GET, FEATURES, null, token)
                .getBody().get("data");
        JsonNode otherFeature = null;
        for (JsonNode f : catalog) {
            if (!f.get("id").asText().equals(feature.get("id").asText())) {
                otherFeature = f;
                break;
            }
        }
        assertThat(otherFeature).isNotNull();
        ResponseEntity<JsonNode> orphan = exchange(
                HttpMethod.POST, CMS + "/plan-items",
                Map.of(
                        "planId", planId,
                        "featureId", otherFeature.get("id").asText()),
                token);
        assertThat(orphan.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }


    @Test
    void cmsEndpoints_requirePermission() {

        String adminToken = platformAccessToken();

        JsonNode role = exchange(HttpMethod.POST, "/api/v1/platform/roles", Map.of(
                "name", "No CMS " + uniqueSuffix(),
                "description", "Role without cms permissions",
                "system", false,
                "active", true,
                "permissionIds", List.of()
        ), adminToken).getBody().get("data");

        String email = "cms-denied-" + uniqueSuffix() + "@example.com";
        postForData("/api/v1/platform/users", Map.of(
                "firstName", "No",
                "lastName", "Cms",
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
                HttpMethod.GET, CMS + "/features", null, limitedToken);
        assertThat(denied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> deniedHome = exchange(
                HttpMethod.GET, CMS + "/home", null, limitedToken);
        assertThat(deniedHome.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Unauthenticated admin call -> 401.
        ResponseEntity<JsonNode> anonymous = exchange(
                HttpMethod.GET, CMS + "/features", null, null);
        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
