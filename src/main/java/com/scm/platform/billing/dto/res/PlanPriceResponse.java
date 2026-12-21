package com.scm.platform.billing.dto.res;

import com.scm.platform.billing.enums.BillingInterval;

import java.time.Instant;
import java.util.UUID;

public record PlanPriceResponse(
        UUID id,
        BillingInterval interval,
        Long amount,
        String currency,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
