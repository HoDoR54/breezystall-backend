package com.breezystall.platform.billing.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.billing.dto.req.PlanFeatureRequest;
import com.breezystall.platform.billing.dto.req.PlanPriceRequest;
import com.breezystall.platform.billing.dto.req.PlanRequest;
import com.breezystall.platform.billing.dto.res.PlanFeatureResponse;
import com.breezystall.platform.billing.dto.res.PlanPriceResponse;
import com.breezystall.platform.billing.dto.res.PlanResponse;
import com.breezystall.platform.billing.entity.Feature;
import com.breezystall.platform.billing.entity.Plan;
import com.breezystall.platform.billing.entity.PlanFeature;
import com.breezystall.platform.billing.entity.PlanPrice;
import com.breezystall.platform.billing.mapper.PlanMapper;
import com.breezystall.platform.billing.repository.FeatureRepository;
import com.breezystall.platform.billing.repository.PlanFeatureRepository;
import com.breezystall.platform.billing.repository.PlanPriceRepository;
import com.breezystall.platform.billing.repository.PlanRepository;
import com.breezystall.platform.billing.repository.TenantSubscriptionRepository;
import com.breezystall.platform.billing.service.PlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PlanServiceImpl implements PlanService {

    private final PlanRepository planRepository;
    private final PlanPriceRepository planPriceRepository;
    private final PlanFeatureRepository planFeatureRepository;
    private final FeatureRepository featureRepository;
    private final TenantSubscriptionRepository tenantSubscriptionRepository;
    private final PlanMapper planMapper;


    @Override
    @Audit(
            action = "CREATE",
            resource = "PLAN",
            description = "Create a subscription plan",
            entityId = "#result.id()"
    )
    public PlanResponse create(PlanRequest request) {

        String slug = resolveSlug(request);

        if (planRepository.existsBySlug(slug)) {
            throw DuplicateResourceException.of(
                    "plan slug",
                    slug,
                    "PLAN_SLUG_ALREADY_EXISTS"
            );
        }

        validatePrices(request.getPrices());
        validateFeatures(request.getFeatures());

        boolean recommended = Boolean.TRUE.equals(request.getIsRecommended());
        if (recommended) {
            planRepository.clearAllRecommended();
        }

        Plan plan = planRepository.save(Plan.builder()
                .slug(slug)
                .name(request.getName())
                .description(blankToNull(request.getDescription()))
                .trialDays(request.getTrialDays())
                .active(request.getActive() == null || request.getActive())
                .sortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder())
                .isRecommended(recommended)
                .build());

        savePrices(plan.getId(), request.getPrices());
        saveFeatures(plan.getId(), request.getFeatures());

        return toResponse(plan);
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<PlanResponse> getAll(PageRequestDto pageRequest) {

        Sort sort = Sort.by(pageRequest.getDirection(), pageRequest.getSortBy());
        Pageable pageable = PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), sort);

        return PageMapper.from(
                planRepository.findAll(pageable)
                        .map(this::toResponse)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public PlanResponse getById(UUID id) {

        return toResponse(findPlan(id));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Update a subscription plan",
            entityId = "#id"
    )
    public PlanResponse update(UUID id, PlanRequest request) {

        Plan plan = findPlan(id);

        String slug = resolveSlug(request);

        if (!slug.equals(plan.getSlug()) && planRepository.existsBySlug(slug)) {
            throw DuplicateResourceException.of(
                    "plan slug",
                    slug,
                    "PLAN_SLUG_ALREADY_EXISTS"
            );
        }

        validatePrices(request.getPrices());
        validateFeatures(request.getFeatures());

        plan.setSlug(slug);
        plan.setName(request.getName());
        plan.setDescription(blankToNull(request.getDescription()));
        plan.setTrialDays(request.getTrialDays());
        if (request.getActive() != null) {
            plan.setActive(request.getActive());
        }
        if (request.getSortOrder() != null) {
            plan.setSortOrder(request.getSortOrder());
        }
        if (request.getIsRecommended() != null) {
            if (request.getIsRecommended()) {
                planRepository.clearRecommendedExcept(plan.getId());
            }
            plan.setRecommended(request.getIsRecommended());
        }

        planRepository.save(plan);

        // Prices and features are fully replaced on update.
        planPriceRepository.deleteByPlanId(plan.getId());
        planFeatureRepository.deleteByPlanId(plan.getId());
        savePrices(plan.getId(), request.getPrices());
        saveFeatures(plan.getId(), request.getFeatures());

        return toResponse(plan);
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Activate a subscription plan",
            entityId = "#id"
    )
    public PlanResponse activate(UUID id) {

        Plan plan = findPlan(id);
        plan.setActive(true);
        planRepository.save(plan);

        return toResponse(plan);
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Deactivate a subscription plan",
            entityId = "#id"
    )
    public PlanResponse deactivate(UUID id) {

        Plan plan = findPlan(id);
        plan.setActive(false);
        if (plan.isRecommended()) {
            plan.setRecommended(false);
        }
        planRepository.save(plan);

        return toResponse(plan);
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "PLAN",
            description = "Toggle the recommended flag on a subscription plan",
            entityId = "#id"
    )
    public PlanResponse toggleRecommended(UUID id) {

        Plan plan = findPlan(id);
        boolean recommended = !plan.isRecommended();
        if (recommended) {
            planRepository.clearRecommendedExcept(plan.getId());
        }
        plan.setRecommended(recommended);
        planRepository.save(plan);

        return toResponse(plan);
    }


    @Override
    @Audit(
            action = "DELETE",
            resource = "PLAN",
            description = "Delete a subscription plan",
            entityId = "#id"
    )
    public void delete(UUID id) {

        Plan plan = findPlan(id);

        if (tenantSubscriptionRepository.existsByPlanId(id)) {
            throw new BusinessException(
                    "Plan is referenced by one or more tenant subscriptions",
                    "PLAN_IN_USE"
            );
        }

        planFeatureRepository.deleteByPlanId(id);
        planPriceRepository.deleteByPlanId(id);
        planRepository.delete(plan);
    }


    private PlanResponse toResponse(Plan plan) {

        List<PlanPriceResponse> prices = planPriceRepository.findByPlanId(plan.getId())
                .stream()
                .map(planMapper::toPriceResponse)
                .toList();

        List<PlanFeature> planFeatures = planFeatureRepository.findByPlanId(plan.getId());

        Set<UUID> featureIds = planFeatures.stream()
                .map(PlanFeature::getFeatureId)
                .collect(Collectors.toSet());

        Map<UUID, Feature> featuresById = featureIds.isEmpty()
                ? Map.of()
                : featureRepository.findAllById(featureIds).stream()
                        .collect(Collectors.toMap(Feature::getId, Function.identity()));

        List<PlanFeatureResponse> features = planFeatures.stream()
                .map(pf -> planMapper.toFeatureResponse(
                        pf,
                        featuresById.get(pf.getFeatureId())
                ))
                .toList();

        return planMapper.toResponse(plan, prices, features);
    }


    private void savePrices(UUID planId, List<PlanPriceRequest> requests) {

        List<PlanPrice> prices = requests.stream()
                .map(req -> PlanPrice.builder()
                        .planId(planId)
                        .interval(req.getInterval())
                        .amount(req.getAmount())
                        .currency(req.getCurrency().trim().toUpperCase())
                        .active(req.getActive() == null || req.getActive())
                        .build())
                .toList();

        planPriceRepository.saveAll(prices);
    }


    private void saveFeatures(UUID planId, List<PlanFeatureRequest> requests) {

        if (requests == null) {
            return;
        }

        List<PlanFeature> planFeatures = requests.stream()
                .map(req -> PlanFeature.builder()
                        .planId(planId)
                        .featureId(req.getFeatureId())
                        .limitValue(req.getLimitValue())
                        .config(req.getConfig())
                        .build())
                .toList();

        planFeatureRepository.saveAll(planFeatures);
    }


    private void validatePrices(List<PlanPriceRequest> prices) {

        Set<com.breezystall.platform.billing.enums.BillingInterval> seen = new HashSet<>();

        for (PlanPriceRequest price : prices) {
            if (!seen.add(price.getInterval())) {
                throw new BadRequestException(
                        "Duplicate billing interval: " + price.getInterval(),
                        "DUPLICATE_BILLING_INTERVAL"
                );
            }
        }
    }


    private void validateFeatures(List<PlanFeatureRequest> requests) {

        if (requests == null) {
            return;
        }

        Set<UUID> seen = new HashSet<>();

        for (PlanFeatureRequest request : requests) {
            if (!seen.add(request.getFeatureId())) {
                throw new BadRequestException(
                        "Duplicate feature in plan: " + request.getFeatureId(),
                        "DUPLICATE_PLAN_FEATURE"
                );
            }

            if (!featureRepository.existsById(request.getFeatureId())) {
                throw ResourceNotFoundException.of(
                        "Feature",
                        request.getFeatureId(),
                        "FEATURE_NOT_FOUND"
                );
            }
        }
    }


    private Plan findPlan(UUID id) {

        return planRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Plan",
                        id,
                        "PLAN_NOT_FOUND"
                ));
    }


    private String resolveSlug(PlanRequest request) {

        String source = request.getSlug() != null && !request.getSlug().isBlank()
                ? request.getSlug()
                : request.getName();

        return source
                .trim()
                .toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-{2,}", "-");
    }


    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
