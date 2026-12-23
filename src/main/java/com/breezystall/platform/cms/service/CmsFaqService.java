package com.breezystall.platform.cms.service;

import com.breezystall.platform.cms.dto.req.CmsFaqRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsFaqResponse;

import java.util.List;
import java.util.UUID;

public interface CmsFaqService {

    List<CmsFaqResponse> list();

    CmsFaqResponse getById(UUID id);

    CmsFaqResponse create(CmsFaqRequest request);

    CmsFaqResponse update(UUID id, CmsFaqRequest request);

    void delete(UUID id);

    List<CmsFaqResponse> reorder(ReorderRequest request);
}
