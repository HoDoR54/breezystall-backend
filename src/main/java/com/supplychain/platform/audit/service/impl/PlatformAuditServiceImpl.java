package com.supplychain.platform.audit.service.impl;

import com.supplychain.platform.audit.dto.req.CreateAuditRequest;
import com.supplychain.platform.audit.dto.res.AuditResponse;
import com.supplychain.platform.audit.entity.PlatformAuditLog;
import com.supplychain.platform.audit.mapper.PlatformAuditMapper;
import com.supplychain.platform.audit.repository.PlatformAuditRepository;
import com.supplychain.platform.audit.service.PlatformAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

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
            Pageable pageable
    ) {

        return repository.findAll(pageable)
                .map(mapper::toResponse);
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