package com.breezystall.platform.billing.service;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.billing.dto.req.FeatureRequest;
import com.breezystall.platform.billing.dto.res.FeatureResponse;

import java.util.UUID;

public interface FeatureService {

    FeatureResponse create(FeatureRequest request);

    PageResponseDto<FeatureResponse> getAll(PageRequestDto pageRequest);

    FeatureResponse getById(UUID id);

    FeatureResponse update(UUID id, FeatureRequest request);

    void delete(UUID id);
}
