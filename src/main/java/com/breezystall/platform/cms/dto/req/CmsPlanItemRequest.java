package com.breezystall.platform.cms.dto.req;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CmsPlanItemRequest {

    @NotNull(message = "Plan id is required")
    private UUID planId;

    @NotNull(message = "Feature id is required")
    private UUID featureId;

    private String label;

    @Min(value = 0, message = "Sort order cannot be negative")
    private Integer sortOrder;

    private Boolean visible;
}
