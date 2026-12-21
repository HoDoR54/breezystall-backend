package com.breezystall.platform.billing.dto.req;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.UUID;

@Getter
@Setter
public class PlanFeatureRequest {

    @NotNull(message = "Feature id is required")
    private UUID featureId;

    @Min(value = 0, message = "Limit value cannot be negative")
    private Long limitValue;

    private Map<String, Object> config;
}
