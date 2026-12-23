package com.breezystall.common.infrastructure.storage.file;

import com.breezystall.common.infrastructure.storage.FileStorageException;
import com.breezystall.common.infrastructure.storage.FileStorageService;
import com.breezystall.common.infrastructure.storage.StoredObject;
import com.breezystall.common.shared.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Shared multipart upload path for platform and tenant endpoints. Generates
 * server-side object keys, uploads through {@link FileStorageService}, and
 * returns both the internal key (for persistence) and the client-facing
 * response (URL only).
 */
@Service
@RequiredArgsConstructor
public class FileUploadService {

    private static final String FILE_REQUIRED = "FILE_REQUIRED";
    private static final String FILE_TOO_LARGE = "FILE_TOO_LARGE";
    private static final String UNSUPPORTED_FILE_TYPE = "UNSUPPORTED_FILE_TYPE";

    private static final Map<String, String> EXTENSIONS = Map.ofEntries(
            Map.entry("image/avif", "avif"),
            Map.entry("image/bmp", "bmp"),
            Map.entry("image/gif", "gif"),
            Map.entry("image/jpeg", "jpg"),
            Map.entry("image/jpg", "jpg"),
            Map.entry("image/png", "png"),
            Map.entry("image/svg+xml", "svg"),
            Map.entry("image/tiff", "tif"),
            Map.entry("image/webp", "webp"),
            Map.entry("image/x-icon", "ico"),
            Map.entry("image/vnd.microsoft.icon", "ico")
    );

    private final FileStorageService fileStorageService;
    private final FileUrlResolver fileUrlResolver;
    private final FileUploadProperties properties;

    public UploadedFile upload(MultipartFile file, FileUploadContext context) {
        validate(file);

        String contentType = normalizeContentType(file.getContentType());
        String key = buildKey(context, contentType, file.getOriginalFilename());
        StoredObject stored = store(file, key, contentType);
        ResolvedFileUrl accessUrl = fileUrlResolver.resolve(stored.key());

        if (accessUrl == null) {
            throw new FileStorageException("Failed to resolve uploaded file URL", null);
        }

        return new UploadedFile(stored.key(), accessUrl, contentType, stored.size());
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required", FILE_REQUIRED);
        }

        long maxSize = properties.getMaxFileSize().toBytes();
        if (file.getSize() > maxSize) {
            throw new BadRequestException(
                    "File exceeds maximum upload size of " + properties.getMaxFileSize(),
                    FILE_TOO_LARGE
            );
        }

        String contentType = normalizeContentType(file.getContentType());
        if (!isAllowed(contentType)) {
            throw new BadRequestException(
                    "Unsupported file content type: " + contentType,
                    UNSUPPORTED_FILE_TYPE
            );
        }
    }

    private StoredObject store(MultipartFile file, String key, String contentType) {
        try (InputStream inputStream = file.getInputStream()) {
            return fileStorageService.upload(key, inputStream, contentType, file.getSize());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read uploaded file", e);
        }
    }

    private boolean isAllowed(String contentType) {
        Set<String> allowed = properties.getAllowedContentTypes();
        return allowed.stream().anyMatch(candidate -> matches(candidate, contentType));
    }

    private boolean matches(String allowed, String contentType) {
        if (allowed.endsWith("/*")) {
            return contentType.startsWith(allowed.substring(0, allowed.length() - 1));
        }
        return allowed.equalsIgnoreCase(contentType);
    }

    private String normalizeContentType(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            return "application/octet-stream";
        }
        return contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }

    private String buildKey(
            FileUploadContext context,
            String contentType,
            String originalFilename
    ) {
        StringBuilder key = new StringBuilder();

        switch (context.scope()) {
            case PLATFORM -> key.append("platform/files/");
            case TENANT -> key.append("tenants/")
                    .append(context.tenantId())
                    .append("/files/");
        }

        if (context.userId() != null) {
            key.append(context.userId()).append('/');
        }

        return key
                .append(UUID.randomUUID())
                .append('.')
                .append(extensionFor(contentType, originalFilename))
                .toString();
    }

    private String extensionFor(String contentType, String originalFilename) {
        String mapped = EXTENSIONS.get(contentType);
        if (mapped != null) {
            return mapped;
        }

        if (StringUtils.hasText(originalFilename)) {
            int dot = originalFilename.lastIndexOf('.');
            if (dot >= 0 && dot < originalFilename.length() - 1) {
                String extension = originalFilename
                        .substring(dot + 1)
                        .toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]", "");
                if (!extension.isBlank() && extension.length() <= 10) {
                    return extension;
                }
            }
        }

        return "bin";
    }
}
