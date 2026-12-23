package com.breezystall.platform.cms.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.cms.dto.req.CmsFaqRequest;
import com.breezystall.platform.cms.dto.req.ReorderRequest;
import com.breezystall.platform.cms.dto.res.CmsFaqResponse;
import com.breezystall.platform.cms.entity.CmsFaq;
import com.breezystall.platform.cms.mapper.CmsMapper;
import com.breezystall.platform.cms.repository.CmsFaqRepository;
import com.breezystall.platform.cms.service.CmsFaqService;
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
public class CmsFaqServiceImpl implements CmsFaqService {

    private final CmsFaqRepository repository;
    private final CmsMapper cmsMapper;


    @Override
    @Transactional(readOnly = true)
    public List<CmsFaqResponse> list() {

        return repository.findAllByOrderBySortOrderAsc().stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    @Override
    @Transactional(readOnly = true)
    public CmsFaqResponse getById(UUID id) {

        return cmsMapper.toResponse(findById(id));
    }


    @Override
    @Audit(
            action = "CREATE",
            resource = "CMS_FAQ",
            description = "Create a landing page FAQ entry",
            entityId = "#result.id()"
    )
    public CmsFaqResponse create(CmsFaqRequest request) {

        CmsFaq faq = CmsFaq.builder()
                .question(request.getQuestion().trim())
                .answer(request.getAnswer().trim())
                .sortOrder(request.getSortOrder() != null
                        ? request.getSortOrder()
                        : nextSortOrder())
                .build();

        return cmsMapper.toResponse(repository.save(faq));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "CMS_FAQ",
            description = "Update a landing page FAQ entry",
            entityId = "#id"
    )
    public CmsFaqResponse update(UUID id, CmsFaqRequest request) {

        CmsFaq faq = findById(id);

        faq.setQuestion(request.getQuestion().trim());
        faq.setAnswer(request.getAnswer().trim());
        if (request.getSortOrder() != null) {
            faq.setSortOrder(request.getSortOrder());
        }

        return cmsMapper.toResponse(repository.save(faq));
    }


    @Override
    @Audit(
            action = "DELETE",
            resource = "CMS_FAQ",
            description = "Delete a landing page FAQ entry",
            entityId = "#id"
    )
    public void delete(UUID id) {

        repository.delete(findById(id));
    }


    @Override
    @Audit(
            action = "REORDER",
            resource = "CMS_FAQ",
            description = "Reorder landing page FAQ entries"
    )
    public List<CmsFaqResponse> reorder(ReorderRequest request) {

        List<CmsFaq> items = findAllByIds(request.getIds());

        for (int i = 0; i < items.size(); i++) {
            items.get(i).setSortOrder(i);
        }

        return repository.saveAll(items).stream()
                .map(cmsMapper::toResponse)
                .toList();
    }


    private int nextSortOrder() {

        return repository.findAllByOrderBySortOrderAsc().stream()
                .mapToInt(CmsFaq::getSortOrder)
                .max()
                .orElse(-1) + 1;
    }


    private CmsFaq findById(UUID id) {

        return repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "CMS FAQ",
                        id,
                        "CMS_FAQ_NOT_FOUND"
                ));
    }


    private List<CmsFaq> findAllByIds(List<UUID> ids) {

        Map<UUID, CmsFaq> byId = repository.findAllById(ids).stream()
                .collect(Collectors.toMap(CmsFaq::getId, Function.identity()));

        return ids.stream()
                .map(id -> Optional.ofNullable(byId.get(id))
                        .orElseThrow(() -> ResourceNotFoundException.of(
                                "CMS FAQ",
                                id,
                                "CMS_FAQ_NOT_FOUND"
                        )))
                .toList();
    }
}
