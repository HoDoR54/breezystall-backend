package com.breezystall.platform.billing.dto.req;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PlanRequest {

    private String slug;

    @NotBlank(message = "Plan name is required")
    private String name;

    private String description;

    @Min(value = 0, message = "Trial days cannot be negative")
    private Integer trialDays;

    private Boolean active;

    @Min(value = 0, message = "Sort order cannot be negative")
    private Integer sortOrder;

    private Boolean isRecommended;

    @NotEmpty(message = "At least one price is required")
    private List<@Valid PlanPriceRequest> prices;

    private List<@Valid PlanFeatureRequest> features;
}
