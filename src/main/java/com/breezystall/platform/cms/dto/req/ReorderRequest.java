package com.breezystall.platform.cms.dto.req;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class ReorderRequest {

    @NotEmpty(message = "At least one id is required")
    private List<@NotNull(message = "Id cannot be null") UUID> ids;
}
