package com.scm.platform.billing.service;

import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.platform.billing.dto.req.PlanRequest;
import com.scm.platform.billing.dto.res.PlanResponse;

import java.util.UUID;

public interface PlanService {

    PlanResponse create(PlanRequest request);

    PageResponseDto<PlanResponse> getAll(PageRequestDto pageRequest);

    PlanResponse getById(UUID id);

    PlanResponse update(UUID id, PlanRequest request);

    void delete(UUID id);
}
