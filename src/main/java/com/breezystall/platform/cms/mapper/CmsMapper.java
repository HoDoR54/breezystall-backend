package com.breezystall.platform.cms.mapper;

import com.breezystall.common.infrastructure.config.MapperConfiguration;
import com.breezystall.platform.cms.dto.res.CmsFaqResponse;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;
import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import com.breezystall.platform.cms.dto.res.CmsStepResponse;
import com.breezystall.platform.cms.entity.CmsFaq;
import com.breezystall.platform.cms.entity.CmsFeature;
import com.breezystall.platform.cms.entity.CmsHome;
import com.breezystall.platform.cms.entity.CmsStep;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface CmsMapper {

    CmsHomeResponse toResponse(CmsHome home);

    CmsFeatureResponse toResponse(CmsFeature feature);

    CmsStepResponse toResponse(CmsStep step);

    CmsFaqResponse toResponse(CmsFaq faq);
}
