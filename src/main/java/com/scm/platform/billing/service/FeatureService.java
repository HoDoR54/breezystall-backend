package com.scm.platform.billing.service;

import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.platform.billing.dto.req.FeatureRequest;
import com.scm.platform.billing.dto.res.FeatureResponse;

import java.util.UUID;

public interface FeatureService {

    FeatureResponse create(FeatureRequest request);

    PageResponseDto<FeatureResponse> getAll(PageRequestDto pageRequest);

    FeatureResponse getById(UUID id);

    FeatureResponse update(UUID id, FeatureRequest request);

    void delete(UUID id);
}
