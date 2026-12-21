package com.scm.platform.billing.mapper;

import com.scm.common.infrastructure.config.MapperConfiguration;
import com.scm.platform.billing.dto.res.FeatureResponse;
import com.scm.platform.billing.entity.Feature;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface FeatureMapper {

    FeatureResponse toResponse(Feature feature);
}
