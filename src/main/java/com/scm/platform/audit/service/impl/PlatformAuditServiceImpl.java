package com.scm.platform.audit.service.impl;

import com.scm.platform.audit.dto.req.AuditFilter;
import com.scm.platform.audit.dto.req.CreateAuditRequest;
import com.scm.platform.audit.dto.res.AuditResponse;
import com.scm.platform.audit.entity.PlatformAuditLog;
import com.scm.platform.audit.mapper.PlatformAuditMapper;
import com.scm.platform.audit.repository.PlatformAuditRepository;
import com.scm.platform.audit.service.PlatformAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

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
    public Page<AuditResponse> getAll(
            Pageable pageable,
            AuditFilter filter
    ) {

        AuditFilter f = filter == null ? AuditFilter.none() : filter;

        return repository.search(
                        f.requestId(),
                        f.success(),
                        f.resource(),
                        f.dateFrom(),
                        f.dateTo(),
                        f.search(),
                        pageable
                )
                .map(mapper::toResponse);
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