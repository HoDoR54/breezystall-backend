package com.breezystall.platform.billing.dto.res;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PlanResponse(
        UUID id,
        String slug,
        String name,
        String description,
        Integer trialDays,
        boolean active,
        int sortOrder,
        boolean isRecommended,
        List<PlanPriceResponse> prices,
        List<PlanFeatureResponse> features,
        Instant createdAt,
        Instant updatedAt
) {
}
