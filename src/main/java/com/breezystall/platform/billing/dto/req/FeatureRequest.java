package com.breezystall.platform.billing.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FeatureRequest {

    @NotBlank(message = "Feature code is required")
    @Size(max = 100, message = "Feature code must be at most 100 characters")
    private String code;

    @NotBlank(message = "Feature name is required")
    private String name;

    @Size(max = 100, message = "Category must be at most 100 characters")
    private String category;

    private String description;

    private Boolean active;
}
