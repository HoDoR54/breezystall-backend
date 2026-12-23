package com.breezystall.platform.cms.dto.res;

import java.time.Instant;
import java.util.UUID;

public record CmsFeatureResponse(
        UUID id,
        String title,
        String description,
        int sortOrder,
        Instant createdAt,
        Instant updatedAt
) {
}
