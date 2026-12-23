package com.breezystall.platform.cms.service;

import com.breezystall.platform.cms.dto.req.CmsFeatureRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;

import java.util.List;
import java.util.UUID;

public interface CmsFeatureService {

    List<CmsFeatureResponse> list();

    CmsFeatureResponse getById(UUID id);

    CmsFeatureResponse create(CmsFeatureRequest request);

    CmsFeatureResponse update(UUID id, CmsFeatureRequest request);

    void delete(UUID id);

    List<CmsFeatureResponse> reorder(ReorderRequest request);
}
