package com.breezystall.common.infrastructure.storage;

/**
 * Metadata for a stored object. {@code etag} is the provider's entity tag —
 * usable for cache validators and conditional requests, not a content hash.
 */
public record StoredObject(String key, String etag, long size) {
}
