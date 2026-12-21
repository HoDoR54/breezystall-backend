package com.breezystall.platform.billing.service;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.billing.dto.req.PlanRequest;
import com.breezystall.platform.billing.dto.res.PlanResponse;

import java.util.UUID;

public interface PlanService {

    PlanResponse create(PlanRequest request);

    PageResponseDto<PlanResponse> getAll(PageRequestDto pageRequest);

    PlanResponse getById(UUID id);

    PlanResponse update(UUID id, PlanRequest request);

    void delete(UUID id);
}
