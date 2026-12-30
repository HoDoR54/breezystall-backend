package com.breezystall.common.infrastructure.storage.file;

import com.breezystall.AbstractPostgresIT;
import com.breezystall.common.infrastructure.storage.FileStorageService;
import com.breezystall.common.infrastructure.storage.StoredObject;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileUploadIT extends AbstractPostgresIT {

    private static final byte[] FILE_BYTES = "fake-image-bytes".getBytes();

    @MockitoBean
    private FileStorageService fileStorageService;

    @Autowired
    private FileUploadService fileUploadService;

    @Test
    void platformUpload_returnsAccessUrlWithoutExposingKey() {
        String token = platformAccessToken();
        stubStorage();

        ResponseEntity<JsonNode> response = upload("/api/v1/platform/files", token);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = response.getBody().get("data");
        assertThat(data.get("fileUrl").asText()).startsWith("https://files.example/platform/files/");
        assertThat(data.get("contentType").asText()).isEqualTo("image/png");
        assertThat(data.get("size").asLong()).isEqualTo(FILE_BYTES.length);
        assertThat(data.has("fileKey")).isFalse();
        assertThat(data.has("key")).isFalse();

        String key = uploadedKey();
        assertThat(key).startsWith("platform/files/");
        assertThat(key).endsWith(".png");
        verify(fileStorageService).resolveAccessUrl(eq(key), any(Duration.class));
    }

    @Test
    void tenantUpload_returnsTenantScopedAccessUrl() {
        String platformToken = platformAccessToken();
        String suffix = uniqueSuffix();
        String contactEmail = "root-" + suffix + "@example.com";
        String databaseName = "tenant_files_" + suffix;

        JsonNode tenant = createTenant(
                "File Tenant " + suffix, contactEmail, databaseName, platformToken);
        String tenantId = tenant.get("id").asText();
        String slug = tenant.get("slug").asText();
        String tempPassword = tenant.get("rootUser").get("temporaryPassword").asText();
        String tenantToken = tenantAccessTokenAfterPasswordChange(
                slug, contactEmail, tempPassword, "it-files-password-" + suffix);

        stubStorage();
        ResponseEntity<JsonNode> response = upload("/api/v1/tenant/files", tenantToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = response.getBody().get("data");
        assertThat(data.get("fileUrl").asText())
                .startsWith("https://files.example/tenants/" + tenantId + "/files/");
        assertThat(data.has("fileKey")).isFalse();

        String key = uploadedKey();
        assertThat(key).startsWith("tenants/" + tenantId + "/files/");
        verify(fileStorageService).resolveAccessUrl(eq(key), any(Duration.class));
    }

    @Test
    void uploadEndpoints_requireFilePermission() {
        String adminToken = platformAccessToken();

        JsonNode platformRole = exchange(
                HttpMethod.POST,
                "/api/v1/platform/roles",
                Map.of(
                        "name", "No Files " + uniqueSuffix(),
                        "description", "Role without file upload permission",
                        "system", false,
                        "active", true,
                        "permissionIds", List.of()
                ),
                adminToken
        ).getBody().get("data");

        String platformEmail = "no-files-" + uniqueSuffix() + "@example.com";
        postForData(
                "/api/v1/platform/users",
                Map.of(
                        "firstName", "No",
                        "lastName", "Files",
                        "email", platformEmail,
                        "password", "password-123",
                        "roleId", platformRole.get("id").asText()
                ),
                adminToken
        );
        String platformToken = platformAccessTokenAfterPasswordChange(
                platformEmail, "password-123", "it-platform-password-" + uniqueSuffix());

        ResponseEntity<JsonNode> platformDenied = upload("/api/v1/platform/files", platformToken);
        assertThat(platformDenied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(platformDenied.getBody().get("errorCode").asText()).isEqualTo("ACCESS_DENIED");

        String suffix = uniqueSuffix();
        String contactEmail = "root-" + suffix + "@example.com";
        JsonNode tenant = createTenant(
                "Denied File Tenant " + suffix,
                contactEmail,
                "tenant_files_denied_" + suffix,
                adminToken
        );
        String slug = tenant.get("slug").asText();
        String rootToken = tenantAccessTokenAfterPasswordChange(
                slug,
                contactEmail,
                tenant.get("rootUser").get("temporaryPassword").asText(),
                "it-root-password-" + suffix
        );

        JsonNode tenantRole = postForData(
                "/api/v1/tenant/roles",
                Map.of(
                        "name", "NO_FILES_" + suffix,
                        "permissionIds", Set.of()
                ),
                rootToken
        );
        String memberEmail = "member-" + suffix + "@example.com";
        postForData(
                "/api/v1/tenant/users",
                Map.of(
                        "firstName", "No",
                        "lastName", "Files",
                        "email", memberEmail,
                        "password", "password123",
                        "roleId", tenantRole.get("id").asText()
                ),
                rootToken
        );
        String memberToken = tenantAccessTokenAfterPasswordChange(
                slug, memberEmail, "password123", "it-member-password-" + suffix);

        ResponseEntity<JsonNode> tenantDenied = upload("/api/v1/tenant/files", memberToken);
        assertThat(tenantDenied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(tenantDenied.getBody().get("errorCode").asText()).isEqualTo("ACCESS_DENIED");
    }

    private void stubStorage() {
        when(fileStorageService.hasPublicAccessUrl()).thenReturn(false);
        when(fileStorageService.upload(
                anyString(), any(InputStream.class), eq("image/png"), anyLong()))
                .thenAnswer(invocation -> {
                    long size = invocation.getArgument(3);
                    return new StoredObject(invocation.getArgument(0), "etag", size);
                });
        when(fileStorageService.resolveAccessUrl(anyString(), any(Duration.class)))
                .thenAnswer(invocation -> "https://files.example/"
                        + invocation.getArgument(0) + "?signed=true");
    }

    private String uploadedKey() {
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(fileStorageService).upload(
                keyCaptor.capture(),
                any(InputStream.class),
                eq("image/png"),
                eq((long) FILE_BYTES.length)
        );
        return keyCaptor.getValue();
    }

    private ResponseEntity<JsonNode> upload(String path, String token) {
        ByteArrayResource fileResource = new ByteArrayResource(FILE_BYTES) {
            @Override
            public String getFilename() {
                return "avatar.png";
            }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.IMAGE_PNG);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(fileResource, partHeaders));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(token);

        return restTemplate.exchange(
                path,
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                JsonNode.class
        );
    }
}
