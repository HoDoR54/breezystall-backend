package com.breezystall.platform.billing.dto.res;

import java.util.Map;
import java.util.UUID;

public record PlanFeatureResponse(
        UUID id,
        UUID featureId,
        String featureCode,
        String featureName,
        Long limitValue,
        Map<String, Object> config
) {
}
