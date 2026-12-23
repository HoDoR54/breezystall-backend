package com.breezystall.platform.cms.service;

import com.breezystall.platform.cms.dto.req.CmsStepRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsStepResponse;

import java.util.List;
import java.util.UUID;

public interface CmsStepService {

    List<CmsStepResponse> list();

    CmsStepResponse getById(UUID id);

    CmsStepResponse create(CmsStepRequest request);

    CmsStepResponse update(UUID id, CmsStepRequest request);

    void delete(UUID id);

    List<CmsStepResponse> reorder(ReorderRequest request);
}
