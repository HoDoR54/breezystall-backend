package com.scm.platform.audit.service;

import com.scm.platform.audit.dto.req.AuditFilter;
import com.scm.platform.audit.dto.req.CreateAuditRequest;
import com.scm.platform.audit.dto.res.AuditRequestGroupResponse;
import com.scm.platform.audit.dto.res.AuditResponse;
import com.scm.platform.audit.entity.PlatformAuditLog;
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
