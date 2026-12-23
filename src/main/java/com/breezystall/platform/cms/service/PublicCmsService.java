package com.breezystall.platform.cms.service;

import com.breezystall.platform.cms.dto.res.CmsFaqResponse;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;
import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import com.breezystall.platform.cms.dto.res.CmsStepResponse;
import com.breezystall.platform.cms.dto.res.PublicPlanResponse;

import java.util.List;

public interface PublicCmsService {

    CmsHomeResponse getHome();

    List<CmsFeatureResponse> listFeatures();

    List<CmsStepResponse> listSteps();

    List<CmsFaqResponse> listFaqs();

    List<PublicPlanResponse> listPlans();
}
