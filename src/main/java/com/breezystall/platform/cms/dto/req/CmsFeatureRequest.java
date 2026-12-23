package com.breezystall.platform.cms.dto.req;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CmsFeatureRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @Min(value = 0, message = "Sort order cannot be negative")
    private Integer sortOrder;
}
