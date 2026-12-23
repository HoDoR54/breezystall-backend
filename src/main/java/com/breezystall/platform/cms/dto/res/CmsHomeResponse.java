package com.breezystall.platform.cms.dto.res;

import com.breezystall.common.infrastructure.storage.file.FileUrl;

import java.time.Instant;
import java.util.UUID;

public record CmsHomeResponse(
        UUID id,
        String headline,
        String headlineAccent,
        String subheadline,
        @FileUrl String desktopImageKey,
        @FileUrl String mobileImageKey,
        Instant createdAt,
        Instant updatedAt
) {
}
