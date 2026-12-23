package com.breezystall.common.infrastructure.storage;

import java.io.InputStream;
import java.time.Duration;
import java.util.Optional;

/**
 * Object-storage abstraction. The single implementation,
 * {@code R2FileStorageService}, stores files in Cloudflare R2 (S3-compatible).
 */
public interface FileStorageService {

    /**
     * Stores {@code content} under {@code key}, replacing any existing object.
     */
    StoredObject upload(String key, byte[] content, String contentType);

    /**
     * Streaming variant of {@link #upload(String, byte[], String)} for payloads
     * too large to hold in memory. {@code contentLength} is required because
     * S3 signing needs the body size up front.
     */
    StoredObject upload(String key, InputStream content, String contentType, long contentLength);

    /**
     * Returns the full object content. Throws
     * {@code ResourceNotFoundException} when {@code key} does not exist.
     */
    byte[] download(String key);

    void delete(String key);

    boolean exists(String key);

    Optional<StoredObject> head(String key);

    /**
     * Presigned PUT URL the client can upload to directly, valid for
     * {@code expiresIn}. When {@code contentType} is non-null it is part of the
     * signature — the uploader must send the same {@code Content-Type} header.
     */
    String createPresignedUploadUrl(String key, String contentType, Duration expiresIn);

    /**
     * URL that serves the object to a browser/client. Returns the public URL
     * when a public base URL is configured, otherwise a presigned GET URL
     * valid for {@code expiresIn}.
     */
    String resolveAccessUrl(String key, Duration expiresIn);

    /**
     * Whether {@link #resolveAccessUrl(String, Duration)} returns a stable
     * public URL instead of an expiring presigned URL.
     */
    boolean hasPublicAccessUrl();
}
