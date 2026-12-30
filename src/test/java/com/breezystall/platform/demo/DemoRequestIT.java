package com.breezystall.platform.demo;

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
 * Demo request flow: anonymous submission on the public chain, platform
 * review (list/approve/reject), and approval provisioning a real tenant —
 * verified by logging in to the new workspace with the emailed-equivalent
 * temporary password returned in the approval response.
 */
class DemoRequestIT extends AbstractPostgresIT {

    private static final String PUBLIC = "/api/v1/public/demo-requests";
    private static final String PLATFORM = "/api/v1/platform/demo-requests";


    @Test
    void demoRequestLifecycle_submitApproveLoginReject() {

        String suffix = uniqueSuffix();
        String email = "owner-" + suffix + "@example.com";

        // ---- anonymous submission ----------------------------------------
        JsonNode submitted = postForData(PUBLIC, Map.of(
                "name", "Demo Owner " + suffix,
                "shopName", "Demo Shop " + suffix,
                "phone", "+95970000000",
                "email", email,
                "message", "Sells groceries"
        ), null);

        assertThat(submitted.get("status").asText()).isEqualTo("PENDING");
        assertThat(submitted.get("tenantSlug").isNull()).isTrue();
        UUID requestId = UUID.fromString(submitted.get("id").asText());

        // Validation still applies on the public endpoint.
        ResponseEntity<JsonNode> invalid = exchange(HttpMethod.POST, PUBLIC,
                Map.of("name", "x"), null);
        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Non-POST writes on the public path stay denied.
        ResponseEntity<JsonNode> put = exchange(HttpMethod.PUT, PUBLIC,
                Map.of(), null);
        assertThat(put.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // ---- platform review ----------------------------------------------
        String token = platformAccessToken();

        ResponseEntity<JsonNode> anonymousList = exchange(
                HttpMethod.GET, PLATFORM, null, null);
        assertThat(anonymousList.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        JsonNode page = exchange(HttpMethod.GET, PLATFORM + "?page=0&size=100",
                null, token).getBody();
        assertThat(page.get("success").asBoolean()).isTrue();
        JsonNode items = page.get("data");
        JsonNode found = null;
        for (JsonNode item : items) {
            if (item.get("id").asText().equals(requestId.toString())) {
                found = item;
            }
        }
        assertThat(found).as("submitted request appears in admin list")
                .isNotNull();
        assertThat(found.get("phone").asText()).isEqualTo("+95970000000");
        assertThat(found.get("message").asText()).isEqualTo("Sells groceries");

        // ---- approve → tenant provisioned ---------------------------------
        JsonNode approval = postForData(
                PLATFORM + "/" + requestId + "/approve", null, token);

        assertThat(approval.get("request").get("status").asText())
                .isEqualTo("APPROVED");
        String slug = approval.get("tenantSlug").asText();
        String temporaryPassword = approval.get("temporaryPassword").asText();
        assertThat(slug).isNotBlank();
        assertThat(temporaryPassword).isNotBlank();

        // The approved request is linked to its workspace.
        JsonNode afterApprove = exchange(
                HttpMethod.GET, PLATFORM + "?page=0&size=100", null, token)
                .getBody().get("data");
        for (JsonNode item : afterApprove) {
            if (item.get("id").asText().equals(requestId.toString())) {
                assertThat(item.get("tenantSlug").asText()).isEqualTo(slug);
                assertThat(item.get("reviewedAt").isNull()).isFalse();
            }
        }

        // The provisioned workspace actually works: owner can log in. The
        // admin-issued temporary password means the first-login reset is
        // still required.
        String tenantToken = tenantAccessToken(slug, email, temporaryPassword);
        assertThat(tenantToken).isNotBlank();

        ResponseEntity<JsonNode> me = exchange(
                HttpMethod.GET, "/api/v1/tenant/auth/me", null, tenantToken);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody().get("data").get("mustChangePassword").asBoolean())
                .isTrue();

        // Double-approve is rejected.
        ResponseEntity<JsonNode> reapprove = exchange(
                HttpMethod.POST, PLATFORM + "/" + requestId + "/approve",
                null, token);
        assertThat(reapprove.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(reapprove.getBody().get("errorCode").asText())
                .isEqualTo("DEMO_REQUEST_NOT_PENDING");

        // ---- reject path ----------------------------------------------------
        JsonNode second = postForData(PUBLIC, Map.of(
                "name", "Reject Me",
                "shopName", "Reject Shop " + suffix,
                "phone", "+95971111111",
                "email", "reject-" + suffix + "@example.com"
        ), null);
        UUID secondId = UUID.fromString(second.get("id").asText());

        JsonNode rejected = postForData(
                PLATFORM + "/" + secondId + "/reject", null, token);
        assertThat(rejected.get("status").asText()).isEqualTo("REJECTED");
        assertThat(rejected.get("tenantSlug").isNull()).isTrue();

        ResponseEntity<JsonNode> rereject = exchange(
                HttpMethod.POST, PLATFORM + "/" + secondId + "/reject",
                null, token);
        assertThat(rereject.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Unknown id -> 404.
        ResponseEntity<JsonNode> missing = exchange(
                HttpMethod.POST, PLATFORM + "/" + UUID.randomUUID() + "/approve",
                null, token);
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
