package com.breezystall.platform.cms.dto.res;

import java.time.Instant;
import java.util.UUID;

public record CmsFaqResponse(
        UUID id,
        String question,
        String answer,
        int sortOrder,
        Instant createdAt,
        Instant updatedAt
) {
}
