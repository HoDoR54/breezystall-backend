package com.breezystall.common.infrastructure.storage.file;

import com.breezystall.common.infrastructure.storage.FileStorageService;
import com.breezystall.common.infrastructure.storage.StoredObject;
import com.breezystall.common.shared.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import java.io.InputStream;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileUploadServiceTest {

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private FileUrlResolver fileUrlResolver;

    private FileUploadProperties properties;
    private FileUploadService service;

    @BeforeEach
    void setUp() {
        properties = new FileUploadProperties();
        service = new FileUploadService(fileStorageService, fileUrlResolver, properties);
    }

    @Test
    void upload_platformFile_generatesScopedKeyAndReturnsUrlOnly() {
        UUID userId = UUID.randomUUID();
        byte[] bytes = "fake-png".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", bytes);

        stubStorageAndResolver(bytes.length);

        UploadedFile uploaded = service.upload(
                file,
                FileUploadContext.platform(userId)
        );

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(fileStorageService).upload(
                keyCaptor.capture(),
                any(InputStream.class),
                eq("image/png"),
                eq((long) bytes.length)
        );

        String key = keyCaptor.getValue();
        assertThat(key).startsWith("platform/files/" + userId + "/");
        assertThat(key).endsWith(".png");
        assertThat(uploaded.key()).isEqualTo(key);
        assertThat(uploaded.toResponse().fileUrl())
                .isEqualTo("https://files.example/" + key + "?signed=true");
        assertThat(uploaded.toResponse().contentType()).isEqualTo("image/png");
        assertThat(uploaded.toResponse().size()).isEqualTo(bytes.length);
    }

    @Test
    void upload_tenantFile_includesTenantAndUserInKey() {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        byte[] bytes = "fake-jpg".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", bytes);

        stubStorageAndResolver(bytes.length);

        UploadedFile uploaded = service.upload(
                file,
                FileUploadContext.tenant(tenantId, userId)
        );

        assertThat(uploaded.key())
                .startsWith("tenants/" + tenantId + "/files/" + userId + "/")
                .endsWith(".jpg");
    }

    @Test
    void upload_emptyFile_throwsBadRequest() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> service.upload(
                file,
                FileUploadContext.platform(UUID.randomUUID())
        )).isInstanceOfSatisfying(BadRequestException.class, ex ->
                assertThat(ex.getErrorCode()).isEqualTo("FILE_REQUIRED"));
    }

    @Test
    void upload_unsupportedContentType_throwsBadRequest() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "document.pdf", "application/pdf", "pdf".getBytes());

        assertThatThrownBy(() -> service.upload(
                file,
                FileUploadContext.platform(UUID.randomUUID())
        )).isInstanceOfSatisfying(BadRequestException.class, ex ->
                assertThat(ex.getErrorCode()).isEqualTo("UNSUPPORTED_FILE_TYPE"));
    }

    @Test
    void upload_fileAboveMaxSize_throwsBadRequest() {
        properties.setMaxFileSize(DataSize.ofBytes(3));
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.png", "image/png", "four".getBytes());

        assertThatThrownBy(() -> service.upload(
                file,
                FileUploadContext.platform(UUID.randomUUID())
        )).isInstanceOfSatisfying(BadRequestException.class, ex ->
                assertThat(ex.getErrorCode()).isEqualTo("FILE_TOO_LARGE"));
    }

    private void stubStorageAndResolver(long size) {
        when(fileStorageService.upload(anyString(), any(InputStream.class), anyString(), eq(size)))
                .thenAnswer(invocation -> new StoredObject(
                        invocation.getArgument(0),
                        "etag",
                        size
                ));
        when(fileUrlResolver.resolve(anyString()))
                .thenAnswer(invocation -> new ResolvedFileUrl(
                        "https://files.example/" + invocation.getArgument(0) + "?signed=true",
                        Instant.now().plusSeconds(60)
                ));
    }
}
