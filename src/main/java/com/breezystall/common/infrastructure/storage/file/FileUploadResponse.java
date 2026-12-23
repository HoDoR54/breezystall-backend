package com.breezystall.common.infrastructure.storage.file;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FileUploadResponse(
        String fileUrl,
        Instant urlExpiresAt,
        String contentType,
        long size
) {

    public static FileUploadResponse from(UploadedFile uploadedFile) {
        return new FileUploadResponse(
                uploadedFile.accessUrl().url(),
                uploadedFile.accessUrl().expiresAt(),
                uploadedFile.contentType(),
                uploadedFile.size()
        );
    }
}
