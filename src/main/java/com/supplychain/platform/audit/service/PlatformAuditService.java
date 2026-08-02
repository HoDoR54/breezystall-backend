package com.supplychain.platform.audit.service;

import com.supplychain.platform.audit.dto.req.CreateAuditRequest;
import com.supplychain.platform.audit.dto.res.AuditResponse;
import com.supplychain.platform.audit.entity.PlatformAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PlatformAuditService {

    PlatformAuditLog create(
            CreateAuditRequest request
    );


    Page<AuditResponse> getAll(
            Pageable pageable
    );


    Page<AuditResponse> getByRequestId(
            String requestId,
            Pageable pageable
    );
}