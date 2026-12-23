package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.cms.dto.req.CmsStepRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsStepResponse;
import com.breezystall.platform.cms.entity.CmsStep;
import com.breezystall.platform.cms.mapper.CmsMapper;
import com.breezystall.platform.cms.repository.CmsStepRepository;
import com.breezystall.platform.cms.service.CmsStepService;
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
public class CmsStepServiceImpl implements CmsStepService {

    private final CmsStepRepository repository;
    private final CmsMapper cmsMapper;


    @Override
    @Transactional(readOnly = true)
    public List<CmsStepResponse> list() {

        return repository.findAllByOrderBySortOrderAsc().stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    @Override
    @Transactional(readOnly = true)
    public CmsStepResponse getById(UUID id) {

        return cmsMapper.toResponse(findById(id));
    }


    @Override
    @Audit(
            action = "CREATE",
            resource = "CMS_STEP",
            description = "Create a landing page how-it-works step",
            entityId = "#result.id()"
    )
    public CmsStepResponse create(CmsStepRequest request) {

        CmsStep step = CmsStep.builder()
                .title(request.getTitle().trim())
                .description(blankToNull(request.getDescription()))
                .sortOrder(request.getSortOrder() != null
                        ? request.getSortOrder()
                        : nextSortOrder())
                .build();

        return cmsMapper.toResponse(repository.save(step));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "CMS_STEP",
            description = "Update a landing page how-it-works step",
            entityId = "#id"
    )
    public CmsStepResponse update(UUID id, CmsStepRequest request) {

        CmsStep step = findById(id);

        step.setTitle(request.getTitle().trim());
        step.setDescription(blankToNull(request.getDescription()));
        if (request.getSortOrder() != null) {
            step.setSortOrder(request.getSortOrder());
        }

        return cmsMapper.toResponse(repository.save(step));
    }


    @Override
    @Audit(
            action = "DELETE",
            resource = "CMS_STEP",
            description = "Delete a landing page how-it-works step",
            entityId = "#id"
    )
    public void delete(UUID id) {

        repository.delete(findById(id));
    }


    @Override
    @Audit(
            action = "REORDER",
            resource = "CMS_STEP",
            description = "Reorder landing page how-it-works steps"
    )
    public List<CmsStepResponse> reorder(ReorderRequest request) {

        List<CmsStep> items = findAllByIds(request.getIds());

        for (int i = 0; i < items.size(); i++) {
            items.get(i).setSortOrder(i);
        }

        return repository.saveAll(items).stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    private int nextSortOrder() {

        return repository.findAllByOrderBySortOrderAsc().stream()
                .mapToInt(CmsStep::getSortOrder)
                .max()
                .orElse(-1) + 1;
    }


    private CmsStep findById(UUID id) {

        return repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "CMS step",
                        id,
                        "CMS_STEP_NOT_FOUND"
                ));
    }


    private List<CmsStep> findAllByIds(List<UUID> ids) {

        Map<UUID, CmsStep> byId = repository.findAllById(ids).stream()
                .collect(Collectors.toMap(CmsStep::getId, Function.identity()));

        return ids.stream()
                .map(id -> Optional.ofNullable(byId.get(id))
                        .orElseThrow(() -> ResourceNotFoundException.of(
                                "CMS step",
                                id,
                                "CMS_STEP_NOT_FOUND"
                        )))
                .toList();
    }


    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
