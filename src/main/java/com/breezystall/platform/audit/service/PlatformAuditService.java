package com.breezystall.platform.audit.service;

import com.breezystall.platform.audit.dto.req.AuditFilter;
import com.breezystall.platform.audit.dto.req.CreateAuditRequest;
import com.breezystall.platform.audit.dto.res.AuditRequestGroupResponse;
import com.breezystall.platform.audit.dto.res.AuditResponse;
import com.breezystall.platform.audit.entity.PlatformAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PlatformAuditService {

    PlatformAuditLog create(
            CreateAuditRequest request
    );


    Page<AuditRequestGroupResponse> getAll(
            Pageable pageable,
            AuditFilter filter
    );


    Page<AuditResponse> getByRequestId(
            String requestId,
            Pageable pageable
    );


    List<String> getResources();
}
