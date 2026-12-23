package com.breezystall.common.infrastructure.storage.file;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

import java.time.Duration;
import java.util.Set;

@Component
@Getter
@Setter
@ConfigurationProperties(prefix = "file-upload")
public class FileUploadProperties {

    /** Lifetime of presigned GET URLs returned for stored objects. */
    private Duration accessUrlExpiration = Duration.ofMinutes(15);

    /** Maximum accepted multipart upload size. */
    private DataSize maxFileSize = DataSize.ofMegabytes(10);

    /**
     * Accepted upload content types. Entries may be exact MIME types or a
     * wildcard such as {@code image/*}.
     */
    private Set<String> allowedContentTypes = Set.of(
            "image/avif",
            "image/bmp",
            "image/gif",
            "image/jpeg",
            "image/png",
            "image/tiff",
            "image/webp"
    );
}
