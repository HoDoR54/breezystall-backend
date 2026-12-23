package com.breezystall.platform.cms.dto.res;

import java.time.Instant;
import java.util.UUID;

public record CmsStepResponse(
        UUID id,
        String title,
        String description,
        int sortOrder,
        Instant createdAt,
        Instant updatedAt
) {
}
