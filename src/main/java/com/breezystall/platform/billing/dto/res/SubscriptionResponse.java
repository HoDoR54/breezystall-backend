package com.breezystall.platform.billing.dto.res;

import com.breezystall.platform.billing.enums.BillingInterval;
import com.breezystall.platform.billing.enums.SubscriptionStatus;

import java.time.Instant;
import java.util.UUID;

public record SubscriptionResponse(
        UUID id,
        UUID tenantId,
        String tenantName,
        String tenantSlug,
        UUID planId,
        String planName,
        String planSlug,
        UUID planPriceId,
        BillingInterval interval,
        Long amount,
        String currency,
        SubscriptionStatus status,
        Instant trialEndsAt,
        Instant currentPeriodStart,
        Instant currentPeriodEnd,
        boolean cancelAtPeriodEnd,
        Instant startedAt,
        Instant endedAt,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
}
