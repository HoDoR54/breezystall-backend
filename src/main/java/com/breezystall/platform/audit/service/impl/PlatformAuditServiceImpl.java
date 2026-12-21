package com.breezystall.platform.audit.service.impl;

import com.breezystall.platform.audit.dto.req.AuditFilter;
import com.breezystall.platform.audit.dto.req.CreateAuditRequest;
import com.breezystall.platform.audit.dto.res.AuditRequestGroupResponse;
import com.breezystall.platform.audit.dto.res.AuditResponse;
import com.breezystall.platform.audit.entity.PlatformAuditLog;
import com.breezystall.platform.audit.mapper.PlatformAuditMapper;
import com.breezystall.platform.audit.repository.PlatformAuditRepository;
import com.breezystall.platform.audit.service.PlatformAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlatformAuditServiceImpl implements PlatformAuditService {


    private final PlatformAuditRepository repository;

    private final PlatformAuditMapper mapper;


    @Override
    public PlatformAuditLog create(
            CreateAuditRequest request
    ) {

        return repository.save(
                PlatformAuditLog.builder()
                        .requestId(request.requestId())
                        .userId(request.userId())
                        .action(request.action())
                        .resource(request.resource())
                        .entityId(request.entityId())
                        .description(request.description())
                        .success(request.success())
                        .ipAddress(request.ipAddress())
                        .userAgent(request.userAgent())
                        .metadata(request.metadata())
                        .build()
        );
    }


    @Override
    public Page<AuditRequestGroupResponse> getAll(
            Pageable pageable,
            AuditFilter filter
    ) {

        AuditFilter f = filter == null ? AuditFilter.none() : filter;

        long total = repository.countRequestIds(
                f.requestId(),
                f.success(),
                f.resource(),
                f.dateFrom(),
                f.dateTo(),
                f.search()
        );

        // The group-by query has its own ORDER BY (max(createdAt)), so the
        // pageable sort must be stripped or Spring appends it to the JPQL.
        Pageable unsorted = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        List<String> requestIds = repository.findRequestIds(
                f.requestId(),
                f.success(),
                f.resource(),
                f.dateFrom(),
                f.dateTo(),
                f.search(),
                unsorted
        );

        if (requestIds.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, total);
        }

        Map<String, List<AuditResponse>> itemsByRequest = repository
                .findAllByRequestIdIn(
                        requestIds,
                        Sort.by(Sort.Direction.ASC, "createdAt")
                )
                .stream()
                .map(mapper::toResponse)
                .collect(Collectors.groupingBy(AuditResponse::requestId));

        List<AuditRequestGroupResponse> groups = requestIds.stream()
                .map(requestId -> AuditRequestGroupResponse.builder()
                        .requestId(requestId)
                        .items(itemsByRequest.getOrDefault(requestId, List.of()))
                        .build())
                .toList();

        return new PageImpl<>(groups, pageable, total);
    }


    @Override
    public List<String> getResources() {

        return repository.findDistinctResources();
    }


    @Override
    public Page<AuditResponse> getByRequestId(
            String requestId,
            Pageable pageable
    ) {

        return repository
                .findAllByRequestId(
                        requestId,
                        pageable
                )
                .map(mapper::toResponse);
    }
}
