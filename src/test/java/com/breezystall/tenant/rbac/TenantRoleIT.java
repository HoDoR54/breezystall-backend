package com.breezystall.tenant.rbac;

import com.breezystall.AbstractPostgresIT;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tenant role management end to end: permission catalog, role CRUD with
 * permission assignment, system-role and in-use guards, and permission
 * enforcement on the new endpoints themselves.
 */
class TenantRoleIT extends AbstractPostgresIT {

    private static final String ROOT_ROLE_ID = "00000000-0000-0000-0000-000000000001";

    @Test
    void roleCrud_permissionEnforcementAndGuards() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String contactEmail = "root-" + suffix + "@example.com";
        String databaseName = "tenant_role_" + suffix;

        JsonNode tenant = createTenant(
                "Role Tenant " + suffix, contactEmail, databaseName, platformToken);
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();
        String rootPassword = "it-root-password-" + suffix;
        String rootToken = tenantAccessTokenAfterPasswordChange(
                slug, contactEmail, tempPassword, rootPassword);

        // ---- permission catalog ----------------------------------------------
        ResponseEntity<JsonNode> permissions = exchange(
                HttpMethod.GET, "/api/v1/tenant/permissions", null, rootToken);
        assertThat(permissions.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode permissionList = permissions.getBody().get("data");
        assertThat(permissionList).hasSize(9); // 4 tenant_user + 4 tenant_role + tenant_file

        Map<String, String> permissionIdsByKey = new java.util.HashMap<>();
        for (JsonNode p : permissionList) {
            permissionIdsByKey.put(p.get("key").asText(), p.get("id").asText());
        }
        assertThat(permissionIdsByKey).containsKeys(
                "tenant_user:read", "tenant_role:read", "tenant_role:create",
                "tenant_file:create");

        // ---- ROOT role is listed with all permissions -------------------------
        ResponseEntity<JsonNode> rolesPage = exchange(
                HttpMethod.GET, "/api/v1/tenant/roles?page=0&size=10", null, rootToken);
        assertThat(rolesPage.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode rootRole = findRole(rolesPage.getBody(), "ROOT");
        assertThat(rootRole.get("system").asBoolean()).isTrue();
        assertThat(rootRole.get("permissions")).hasSize(9);

        // ---- create a role with a permission subset ----------------------------
        JsonNode created = postForData(
                "/api/v1/tenant/roles",
                Map.of(
                        "name", "MANAGER-" + suffix,
                        "description", "Manager role",
                        "permissionIds", Set.of(
                                permissionIdsByKey.get("tenant_user:read"),
                                permissionIdsByKey.get("tenant_user:create")
                        )
                ),
                rootToken
        );
        String managerRoleId = created.get("id").asText();
        assertThat(created.get("permissions")).hasSize(2);

        // Duplicate role name -> 409.
        ResponseEntity<JsonNode> dupRole = exchange(
                HttpMethod.POST, "/api/v1/tenant/roles",
                Map.of("name", "MANAGER-" + suffix),
                rootToken);
        assertThat(dupRole.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(dupRole.getBody().get("errorCode").asText())
                .isEqualTo("TENANT_ROLE_NAME_ALREADY_EXISTS");

        // ---- a user with that role gets exactly its permissions -----------------
        String memberEmail = "member-" + suffix + "@example.com";
        JsonNode member = postForData(
                "/api/v1/tenant/users",
                Map.of(
                        "firstName", "Role",
                        "lastName", "Member",
                        "email", memberEmail,
                        "password", "password123",
                        "roleId", managerRoleId
                ),
                rootToken
        );
        UUID memberId = UUID.fromString(member.get("id").asText());

        String memberPassword = "it-member-password-" + suffix;
        String memberToken = tenantAccessTokenAfterPasswordChange(
                slug, memberEmail, "password123", memberPassword);

        // tenant_user:read granted -> users list works.
        ResponseEntity<JsonNode> memberUsers = exchange(
                HttpMethod.GET, "/api/v1/tenant/users?page=0&size=10", null, memberToken);
        assertThat(memberUsers.getStatusCode()).isEqualTo(HttpStatus.OK);

        // tenant_role:read NOT granted -> roles endpoints are 403.
        ResponseEntity<JsonNode> memberRoles = exchange(
                HttpMethod.GET, "/api/v1/tenant/roles?page=0&size=10", null, memberToken);
        assertThat(memberRoles.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(memberRoles.getBody().get("errorCode").asText())
                .isEqualTo("ACCESS_DENIED");

        ResponseEntity<JsonNode> memberPermissions = exchange(
                HttpMethod.GET, "/api/v1/tenant/permissions", null, memberToken);
        assertThat(memberPermissions.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // ---- update the role's permission set -----------------------------------
        JsonNode updated = exchange(
                HttpMethod.PUT, "/api/v1/tenant/roles/" + managerRoleId,
                Map.of(
                        "name", "MANAGER-" + suffix,
                        "permissionIds", Set.of(
                                permissionIdsByKey.get("tenant_role:read")
                        )
                ),
                rootToken).getBody().get("data");
        assertThat(updated.get("permissions")).hasSize(1);
        assertThat(updated.get("permissions").get(0).get("key").asText())
                .isEqualTo("tenant_role:read");

        // Re-login picks up the new permission set: member can now read roles
        // but not users.
        String memberToken2 = tenantAccessToken(slug, memberEmail, memberPassword);
        ResponseEntity<JsonNode> memberRoles2 = exchange(
                HttpMethod.GET, "/api/v1/tenant/roles?page=0&size=10", null, memberToken2);
        assertThat(memberRoles2.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> memberUsers2 = exchange(
                HttpMethod.GET, "/api/v1/tenant/users?page=0&size=10", null, memberToken2);
        assertThat(memberUsers2.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // ---- guards --------------------------------------------------------------
        // ROOT is a system role: cannot delete, cannot change permissions.
        ResponseEntity<JsonNode> deleteRoot = exchange(
                HttpMethod.DELETE, "/api/v1/tenant/roles/" + ROOT_ROLE_ID, null, rootToken);
        assertThat(deleteRoot.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(deleteRoot.getBody().get("errorCode").asText())
                .isEqualTo("TENANT_ROLE_SYSTEM_IMMUTABLE");

        ResponseEntity<JsonNode> rootPermChange = exchange(
                HttpMethod.PUT, "/api/v1/tenant/roles/" + ROOT_ROLE_ID,
                Map.of("name", "ROOT", "permissionIds", Set.of()),
                rootToken);
        assertThat(rootPermChange.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Role still assigned to a user cannot be deleted.
        ResponseEntity<JsonNode> deleteInUse = exchange(
                HttpMethod.DELETE, "/api/v1/tenant/roles/" + managerRoleId, null, rootToken);
        assertThat(deleteInUse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(deleteInUse.getBody().get("errorCode").asText())
                .isEqualTo("TENANT_ROLE_IN_USE");

        // Remove the user, then the role deletes cleanly.
        exchange(HttpMethod.DELETE, "/api/v1/tenant/users/" + memberId, null, rootToken);
        ResponseEntity<JsonNode> deleteRole = exchange(
                HttpMethod.DELETE, "/api/v1/tenant/roles/" + managerRoleId, null, rootToken);
        assertThat(deleteRole.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<JsonNode> roleGone = exchange(
                HttpMethod.GET, "/api/v1/tenant/roles/" + managerRoleId, null, rootToken);
        assertThat(roleGone.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private JsonNode findRole(JsonNode page, String name) {
        for (JsonNode role : page.get("data")) {
            if (role.get("name").asText().equals(name)) {
                return role;
            }
        }
        throw new AssertionError("Role not found in page: " + name);
    }
}
