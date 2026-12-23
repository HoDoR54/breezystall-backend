package com.breezystall.platform.cms.dto.res;

import java.time.Instant;
import java.util.UUID;

public record CmsPlanItemResponse(
        UUID id,
        UUID planId,
        UUID featureId,
        String featureCode,
        String featureName,
        String label,
        int sortOrder,
        boolean visible,
        Instant createdAt,
        Instant updatedAt
) {
}
