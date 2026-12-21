package com.breezystall.platform.billing.dto.req;

import lombok.Getter;
import lombok.Setter;

/**
 * {@code immediate = true} ends the subscription now; otherwise it stays
 * active until the end of the current billing period.
 */
@Getter
@Setter
public class SubscriptionCancelRequest {

    private Boolean immediate;
}
