package com.scm.platform.billing.service.impl;

import com.scm.common.infrastructure.audit.Audit;
import com.scm.common.shared.exception.BusinessException;
import com.scm.common.shared.exception.DuplicateResourceException;
import com.scm.common.shared.exception.ResourceNotFoundException;
import com.scm.common.shared.util.PageMapper;
import com.scm.common.shared.web.pagination.PageRequestDto;
import com.scm.common.shared.web.pagination.PageResponseDto;
import com.scm.platform.billing.dto.req.FeatureRequest;
import com.scm.platform.billing.dto.res.FeatureResponse;
import com.scm.platform.billing.entity.Feature;
import com.scm.platform.billing.mapper.FeatureMapper;
import com.scm.platform.billing.repository.FeatureRepository;
import com.scm.platform.billing.repository.PlanFeatureRepository;
import com.scm.platform.billing.service.FeatureService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class FeatureServiceImpl implements FeatureService {

    private final FeatureRepository featureRepository;
    private final PlanFeatureRepository planFeatureRepository;
    private final FeatureMapper featureMapper;


    @Override
    @Audit(
            action = "CREATE",
            resource = "FEATURE",
            description = "Create a billing feature",
            entityId = "#result.id()"
    )
    public FeatureResponse create(FeatureRequest request) {

        String code = request.getCode().trim().toUpperCase();

        if (featureRepository.existsByCode(code)) {
            throw DuplicateResourceException.of(
                    "feature code",
                    code,
                    "FEATURE_CODE_ALREADY_EXISTS"
            );
        }

        Feature feature = Feature.builder()
                .code(code)
                .name(request.getName())
                .category(blankToNull(request.getCategory()))
                .description(blankToNull(request.getDescription()))
                .active(request.getActive() == null || request.getActive())
                .build();

        return featureMapper.toResponse(featureRepository.save(feature));
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<FeatureResponse> getAll(PageRequestDto pageRequest) {

        Sort sort = Sort.by(pageRequest.getDirection(), pageRequest.getSortBy());
        Pageable pageable = PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), sort);

        return PageMapper.from(
                featureRepository.findAll(pageable)
                        .map(featureMapper::toResponse)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public FeatureResponse getById(UUID id) {

        return featureMapper.toResponse(findFeature(id));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "FEATURE",
            description = "Update a billing feature",
            entityId = "#id"
    )
    public FeatureResponse update(UUID id, FeatureRequest request) {

        Feature feature = findFeature(id);

        String code = request.getCode().trim().toUpperCase();

        if (!code.equals(feature.getCode()) && featureRepository.existsByCode(code)) {
            throw DuplicateResourceException.of(
                    "feature code",
                    code,
                    "FEATURE_CODE_ALREADY_EXISTS"
            );
        }

        feature.setCode(code);
        feature.setName(request.getName());
        feature.setCategory(blankToNull(request.getCategory()));
        feature.setDescription(blankToNull(request.getDescription()));
        if (request.getActive() != null) {
            feature.setActive(request.getActive());
        }

        return featureMapper.toResponse(featureRepository.save(feature));
    }


    @Override
    @Audit(
            action = "DELETE",
            resource = "FEATURE",
            description = "Delete a billing feature",
            entityId = "#id"
    )
    public void delete(UUID id) {

        Feature feature = findFeature(id);

        if (planFeatureRepository.existsByFeatureId(id)) {
            throw new BusinessException(
                    "Feature is assigned to one or more plans",
                    "FEATURE_IN_USE"
            );
        }

        featureRepository.delete(feature);
    }


    private Feature findFeature(UUID id) {

        return featureRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Feature",
                        id,
                        "FEATURE_NOT_FOUND"
                ));
    }


    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
