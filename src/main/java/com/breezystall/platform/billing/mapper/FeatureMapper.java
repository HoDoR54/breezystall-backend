package com.breezystall.platform.billing.mapper;

import com.breezystall.common.infrastructure.config.MapperConfiguration;
import com.breezystall.platform.billing.dto.res.FeatureResponse;
import com.breezystall.platform.billing.entity.Feature;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfiguration.class)
public interface FeatureMapper {

    FeatureResponse toResponse(Feature feature);
}
