package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.billing.entity.Feature;
import com.breezystall.platform.billing.repository.FeatureRepository;
import com.breezystall.platform.billing.repository.PlanFeatureRepository;
import com.breezystall.platform.billing.repository.PlanRepository;
import com.breezystall.platform.cms.dto.req.CmsPlanItemRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsPlanItemResponse;
import com.breezystall.platform.cms.entity.CmsPlanItem;
import com.breezystall.platform.cms.repository.CmsPlanItemRepository;
import com.breezystall.platform.cms.service.CmsPlanItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CmsPlanItemServiceImpl implements CmsPlanItemService {

    private final CmsPlanItemRepository repository;
    private final PlanRepository planRepository;
    private final PlanFeatureRepository planFeatureRepository;
    private final FeatureRepository featureRepository;


    @Override
    @Transactional(readOnly = true)
    public List<CmsPlanItemResponse> listByPlan(UUID planId) {

        return repository.findByPlanIdOrderBySortOrderAsc(planId).stream()
                .map(this::toResponse)
                .toList();
    }


    @Override
    @Transactional(readOnly = true)
    public CmsPlanItemResponse getById(UUID id) {

        return toResponse(findById(id));
    }


    @Override
    @Audit(
            action = "CREATE",
            resource = "CMS_PLAN_ITEM",
            description = "Add a website bullet to a plan",
            entityId = "#result.id()"
    )
    public CmsPlanItemResponse create(CmsPlanItemRequest request) {

        UUID planId = request.getPlanId();
        UUID featureId = request.getFeatureId();

        if (!planRepository.existsById(planId)) {
            throw ResourceNotFoundException.of("Plan", planId, "PLAN_NOT_FOUND");
        }
        if (!planFeatureRepository.existsByPlanIdAndFeatureId(planId, featureId)) {
            throw ResourceNotFoundException.of(
                    "Plan feature",
                    planId + "/" + featureId,
                    "PLAN_FEATURE_NOT_FOUND"
            );
        }
        if (repository.existsByPlanIdAndFeatureId(planId, featureId)) {
            throw DuplicateResourceException.of(
                    "plan website item",
                    planId + "/" + featureId,
                    "DUPLICATE_PLAN_ITEM"
            );
        }

        CmsPlanItem item = CmsPlanItem.builder()
                .planId(planId)
                .featureId(featureId)
                .label(blankToNull(request.getLabel()))
                .sortOrder(request.getSortOrder() != null
                        ? request.getSortOrder()
                        : nextSortOrder(planId))
                .visible(request.getVisible() == null || request.getVisible())
                .build();

        return toResponse(repository.save(item));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "CMS_PLAN_ITEM",
            description = "Update a plan website bullet",
            entityId = "#id"
    )
    public CmsPlanItemResponse update(UUID id, CmsPlanItemRequest request) {

        CmsPlanItem item = findById(id);

        item.setLabel(blankToNull(request.getLabel()));
        if (request.getSortOrder() != null) {
            item.setSortOrder(request.getSortOrder());
        }
        if (request.getVisible() != null) {
            item.setVisible(request.getVisible());
        }

        return toResponse(repository.save(item));
    }


    @Override
    @Audit(
            action = "DELETE",
            resource = "CMS_PLAN_ITEM",
            description = "Remove a plan website bullet",
            entityId = "#id"
    )
    public void delete(UUID id) {

        repository.delete(findById(id));
    }


    @Override
    @Audit(
            action = "REORDER",
            resource = "CMS_PLAN_ITEM",
            description = "Reorder plan website bullets"
    )
    public List<CmsPlanItemResponse> reorder(ReorderRequest request) {

        List<CmsPlanItem> items = findAllByIds(request.getIds());

        for (int i = 0; i < items.size(); i++) {
            items.get(i).setSortOrder(i);
        }

        return repository.saveAll(items).stream()
                .map(this::toResponse)
                .toList();
    }


    private int nextSortOrder(UUID planId) {

        return repository.findByPlanIdOrderBySortOrderAsc(planId).stream()
                .mapToInt(CmsPlanItem::getSortOrder)
                .max()
                .orElse(-1) + 1;
    }


    private CmsPlanItem findById(UUID id) {

        return repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "CMS plan item",
                        id,
                        "CMS_PLAN_ITEM_NOT_FOUND"
                ));
    }


    private List<CmsPlanItem> findAllByIds(List<UUID> ids) {

        Map<UUID, CmsPlanItem> byId = repository.findAllById(ids).stream()
                .collect(Collectors.toMap(CmsPlanItem::getId, Function.identity()));

        return ids.stream()
                .map(id -> Optional.ofNullable(byId.get(id))
                        .orElseThrow(() -> ResourceNotFoundException.of(
                                "CMS plan item",
                                id,
                                "CMS_PLAN_ITEM_NOT_FOUND"
                        )))
                .toList();
    }


    private CmsPlanItemResponse toResponse(CmsPlanItem item) {

        Feature feature = featureRepository.findById(item.getFeatureId())
                .orElse(null);

        return new CmsPlanItemResponse(
                item.getId(),
                item.getPlanId(),
                item.getFeatureId(),
                feature != null ? feature.getCode() : null,
                feature != null ? feature.getName() : null,
                item.getLabel(),
                item.getSortOrder(),
                item.isVisible(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }


    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
