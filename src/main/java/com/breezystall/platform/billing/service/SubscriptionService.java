package com.breezystall.platform.billing.service;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.billing.dto.req.SubscriptionCancelRequest;
import com.breezystall.platform.billing.dto.req.SubscriptionRequest;
import com.breezystall.platform.billing.dto.req.SubscriptionStatusRequest;
import com.breezystall.platform.billing.dto.res.SubscriptionResponse;
import com.breezystall.platform.billing.enums.SubscriptionStatus;

import java.util.UUID;

public interface SubscriptionService {

    SubscriptionResponse create(UUID tenantId, SubscriptionRequest request);

    PageResponseDto<SubscriptionResponse> getAll(PageRequestDto pageRequest);

    SubscriptionResponse getByTenant(UUID tenantId);

    SubscriptionResponse getById(UUID id);

    SubscriptionResponse updateStatus(UUID id, SubscriptionStatusRequest request);

    SubscriptionResponse cancel(UUID id, SubscriptionCancelRequest request);
}
