package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.billing.entity.Feature;
import com.breezystall.platform.billing.entity.Plan;
import com.breezystall.platform.billing.repository.FeatureRepository;
import com.breezystall.platform.billing.repository.PlanRepository;
import com.breezystall.platform.cms.dto.res.CmsFaqResponse;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;
import com.breezystall.platform.cms.dto.res.CmsHomeResponse;
import com.breezystall.platform.cms.dto.res.CmsStepResponse;
import com.breezystall.platform.cms.dto.res.PublicPlanResponse;
import com.breezystall.platform.cms.entity.CmsPlanItem;
import com.breezystall.platform.cms.mapper.CmsMapper;
import com.breezystall.platform.cms.repository.CmsFaqRepository;
import com.breezystall.platform.cms.repository.CmsFeatureRepository;
import com.breezystall.platform.cms.repository.CmsHomeRepository;
import com.breezystall.platform.cms.repository.CmsPlanItemRepository;
import com.breezystall.platform.cms.repository.CmsStepRepository;
import com.breezystall.platform.cms.service.PublicCmsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicCmsServiceImpl implements PublicCmsService {

    private final CmsHomeRepository homeRepository;
    private final CmsFeatureRepository featureRepository;
    private final CmsStepRepository stepRepository;
    private final CmsFaqRepository faqRepository;
    private final CmsPlanItemRepository planItemRepository;
    private final PlanRepository planRepository;
    private final FeatureRepository billingFeatureRepository;
    private final CmsMapper cmsMapper;


    @Override
    public CmsHomeResponse getHome() {

        return homeRepository.findFirstByOrderByCreatedAtAsc()
                .map(cmsMapper::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "CMS home content",
                        "home",
                        "CMS_HOME_NOT_FOUND"
                ));
    }


    @Override
    public List<CmsFeatureResponse> listFeatures() {

        return featureRepository.findAllByOrderBySortOrderAsc().stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    @Override
    public List<CmsStepResponse> listSteps() {

        return stepRepository.findAllByOrderBySortOrderAsc().stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    @Override
    public List<CmsFaqResponse> listFaqs() {

        return faqRepository.findAllByOrderBySortOrderAsc().stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    @Override
    public List<PublicPlanResponse> listPlans() {

        List<Plan> plans = planRepository.findByActiveTrueOrderBySortOrderAsc();
        if (plans.isEmpty()) {
            return List.of();
        }

        List<CmsPlanItem> items = planItemRepository.findByVisibleTrueOrderBySortOrderAsc();

        Map<UUID, List<CmsPlanItem>> itemsByPlan = items.stream()
                .collect(Collectors.groupingBy(CmsPlanItem::getPlanId));

        Map<UUID, Feature> featuresById = billingFeatureRepository
                .findAllById(items.stream()
                        .map(CmsPlanItem::getFeatureId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Feature::getId, Function.identity()));

        return plans.stream()
                .map(plan -> toPublicPlan(
                        plan,
                        itemsByPlan.getOrDefault(plan.getId(), List.of()),
                        featuresById
                ))
                .toList();
    }


    private PublicPlanResponse toPublicPlan(Plan plan, List<CmsPlanItem> items,
                                            Map<UUID, Feature> featuresById) {

        List<String> features = items.stream()
                .map(item -> bulletText(item, featuresById.get(item.getFeatureId())))
                .filter(text -> text != null && !text.isBlank())
                .toList();

        return new PublicPlanResponse(
                plan.getSlug(),
                plan.getName(),
                plan.getDescription(),
                plan.isRecommended(),
                features
        );
    }


    private String bulletText(CmsPlanItem item, Feature feature) {

        if (item.getLabel() != null && !item.getLabel().isBlank()) {
            return item.getLabel();
        }
        return feature != null ? feature.getName() : null;
    }
}
