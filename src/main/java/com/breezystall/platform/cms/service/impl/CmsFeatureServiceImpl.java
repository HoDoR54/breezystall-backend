package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.cms.dto.req.CmsFeatureRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsFeatureResponse;
import com.breezystall.platform.cms.entity.CmsFeature;
import com.breezystall.platform.cms.mapper.CmsMapper;
import com.breezystall.platform.cms.repository.CmsFeatureRepository;
import com.breezystall.platform.cms.service.CmsFeatureService;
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
public class CmsFeatureServiceImpl implements CmsFeatureService {

    private final CmsFeatureRepository repository;
    private final CmsMapper cmsMapper;


    @Override
    @Transactional(readOnly = true)
    public List<CmsFeatureResponse> list() {

        return repository.findAllByOrderBySortOrderAsc().stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    @Override
    @Transactional(readOnly = true)
    public CmsFeatureResponse getById(UUID id) {

        return cmsMapper.toResponse(findById(id));
    }


    @Override
    @Audit(
            action = "CREATE",
            resource = "CMS_FEATURE",
            description = "Create a landing page feature card",
            entityId = "#result.id()"
    )
    public CmsFeatureResponse create(CmsFeatureRequest request) {

        CmsFeature feature = CmsFeature.builder()
                .title(request.getTitle().trim())
                .description(blankToNull(request.getDescription()))
                .sortOrder(request.getSortOrder() != null
                        ? request.getSortOrder()
                        : nextSortOrder())
                .build();

        return cmsMapper.toResponse(repository.save(feature));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "CMS_FEATURE",
            description = "Update a landing page feature card",
            entityId = "#id"
    )
    public CmsFeatureResponse update(UUID id, CmsFeatureRequest request) {

        CmsFeature feature = findById(id);

        feature.setTitle(request.getTitle().trim());
        feature.setDescription(blankToNull(request.getDescription()));
        if (request.getSortOrder() != null) {
            feature.setSortOrder(request.getSortOrder());
        }

        return cmsMapper.toResponse(repository.save(feature));
    }


    @Override
    @Audit(
            action = "DELETE",
            resource = "CMS_FEATURE",
            description = "Delete a landing page feature card",
            entityId = "#id"
    )
    public void delete(UUID id) {

        repository.delete(findById(id));
    }


    @Override
    @Audit(
            action = "REORDER",
            resource = "CMS_FEATURE",
            description = "Reorder landing page feature cards"
    )
    public List<CmsFeatureResponse> reorder(ReorderRequest request) {

        List<CmsFeature> items = findAllByIds(request.getIds());

        for (int i = 0; i < items.size(); i++) {
            items.get(i).setSortOrder(i);
        }

        return repository.saveAll(items).stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    private int nextSortOrder() {

        return repository.findAllByOrderBySortOrderAsc().stream()
                .mapToInt(CmsFeature::getSortOrder)
                .max()
                .orElse(-1) + 1;
    }


    private CmsFeature findById(UUID id) {

        return repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "CMS feature",
                        id,
                        "CMS_FEATURE_NOT_FOUND"
                ));
    }


    private List<CmsFeature> findAllByIds(List<UUID> ids) {

        Map<UUID, CmsFeature> byId = repository.findAllById(ids).stream()
                .collect(Collectors.toMap(CmsFeature::getId, Function.identity()));

        return ids.stream()
                .map(id -> Optional.ofNullable(byId.get(id))
                        .orElseThrow(() -> ResourceNotFoundException.of(
                                "CMS feature",
                                id,
                                "CMS_FEATURE_NOT_FOUND"
                        )))
                .toList();
    }


    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
