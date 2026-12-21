package com.breezystall.platform.billing.dto.req;

import com.breezystall.platform.billing.enums.BillingInterval;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class SubscriptionRequest {

    @NotNull(message = "Plan id is required")
    private UUID planId;

    @NotNull(message = "Billing interval is required")
    private BillingInterval interval;

    /** Overrides the plan's default trial length; null = use plan default. */
    @Min(value = 0, message = "Trial days cannot be negative")
    private Integer trialDays;

    private String notes;
}
