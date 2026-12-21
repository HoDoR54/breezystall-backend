package com.breezystall.platform.billing.dto.res;

import java.time.Instant;
import java.util.UUID;

public record FeatureResponse(
        UUID id,
        String code,
        String name,
        String category,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
