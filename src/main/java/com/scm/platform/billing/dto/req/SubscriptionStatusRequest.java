package com.scm.platform.billing.dto.req;

import com.scm.platform.billing.enums.SubscriptionStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubscriptionStatusRequest {

    @NotNull(message = "Status is required")
    private SubscriptionStatus status;
}
