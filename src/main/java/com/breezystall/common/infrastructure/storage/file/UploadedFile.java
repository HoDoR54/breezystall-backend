package com.breezystall.common.infrastructure.storage.file;

/**
 * Internal result of a successful upload. {@link #key()} is for server-side
 * persistence only; API responses must expose {@link #toResponse()} instead.
 */
public record UploadedFile(
        String key,
        ResolvedFileUrl accessUrl,
        String contentType,
        long size
) {

    public FileUploadResponse toResponse() {
        return FileUploadResponse.from(this);
    }
}
