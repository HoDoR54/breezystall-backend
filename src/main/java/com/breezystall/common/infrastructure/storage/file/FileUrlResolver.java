package com.breezystall.common.infrastructure.storage.file;

import com.breezystall.common.infrastructure.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class FileUrlResolver {

    private final FileStorageService fileStorageService;
    private final FileUploadProperties properties;

    public ResolvedFileUrl resolve(String key) {
        if (!StringUtils.hasText(key)) {
            return null;
        }

        var expiresIn = properties.getAccessUrlExpiration();
        String url = fileStorageService.resolveAccessUrl(key, expiresIn);
        Instant expiresAt = fileStorageService.hasPublicAccessUrl()
                ? null
                : Instant.now().plus(expiresIn);

        return new ResolvedFileUrl(url, expiresAt);
    }
}
