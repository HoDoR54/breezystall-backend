package com.breezystall.common.infrastructure.storage.file;

import java.time.Instant;

/**
 * Resolved browser-accessible URL for a stored object. {@code expiresAt} is
 * {@code null} when the storage backend serves a stable public URL.
 */
public record ResolvedFileUrl(String url, Instant expiresAt) {
}
