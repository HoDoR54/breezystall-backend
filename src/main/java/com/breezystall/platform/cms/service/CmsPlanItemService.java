package com.breezystall.platform.cms.service;

import com.breezystall.platform.cms.dto.req.CmsPlanItemRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsPlanItemResponse;

import java.util.List;
import java.util.UUID;

public interface CmsPlanItemService {

    List<CmsPlanItemResponse> listByPlan(UUID planId);

    CmsPlanItemResponse getById(UUID id);

    CmsPlanItemResponse create(CmsPlanItemRequest request);

    CmsPlanItemResponse update(UUID id, CmsPlanItemRequest request);

    void delete(UUID id);

    List<CmsPlanItemResponse> reorder(ReorderRequest request);
}
