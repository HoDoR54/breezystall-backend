package com.scm.platform.billing.mapper;

import com.scm.common.infrastructure.config.MapperConfiguration;
import com.scm.platform.billing.dto.res.PlanFeatureResponse;
import com.scm.platform.billing.dto.res.PlanPriceResponse;
import com.scm.platform.billing.dto.res.PlanResponse;
import com.scm.platform.billing.entity.Feature;
import com.scm.platform.billing.entity.Plan;
import com.scm.platform.billing.entity.PlanFeature;
import com.scm.platform.billing.entity.PlanPrice;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MapperConfiguration.class)
public interface PlanMapper {

    PlanPriceResponse toPriceResponse(PlanPrice price);

    @Mapping(target = "id", source = "planFeature.id")
    @Mapping(target = "featureId", source = "planFeature.featureId")
    @Mapping(target = "limitValue", source = "planFeature.limitValue")
    @Mapping(target = "config", source = "planFeature.config")
    @Mapping(target = "featureCode", source = "feature.code")
    @Mapping(target = "featureName", source = "feature.name")
    PlanFeatureResponse toFeatureResponse(PlanFeature planFeature, Feature feature);

    @Mapping(target = "prices", source = "prices")
    @Mapping(target = "features", source = "features")
    PlanResponse toResponse(Plan plan, List<PlanPriceResponse> prices,
                            List<PlanFeatureResponse> features);
}
