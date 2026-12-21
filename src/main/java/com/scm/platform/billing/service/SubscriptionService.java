package com.scm.platform.billing.service;

import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.platform.billing.dto.req.SubscriptionCancelRequest;
import com.scm.platform.billing.dto.req.SubscriptionRequest;
import com.scm.platform.billing.dto.req.SubscriptionStatusRequest;
import com.scm.platform.billing.dto.res.SubscriptionResponse;
import com.scm.platform.billing.enums.SubscriptionStatus;

import java.util.UUID;

public interface SubscriptionService {

    SubscriptionResponse create(UUID tenantId, SubscriptionRequest request);

    PageResponseDto<SubscriptionResponse> getAll(PageRequestDto pageRequest);

    SubscriptionResponse getByTenant(UUID tenantId);

    SubscriptionResponse getById(UUID id);

    SubscriptionResponse updateStatus(UUID id, SubscriptionStatusRequest request);

    SubscriptionResponse cancel(UUID id, SubscriptionCancelRequest request);
}
