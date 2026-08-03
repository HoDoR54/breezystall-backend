package com.supplychain.platform.audit.controller;

import com.supplychain.common.shared.web.ApiPath;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.common.infrastructure.security.authorization.RequirePermission;
import com.supplychain.common.shared.util.PageMapper;
import com.supplychain.common.shared.util.PageableUtils;
import com.supplychain.platform.audit.dto.res.AuditResponse;
import com.supplychain.platform.audit.service.PlatformAuditService;
import com.supplychain.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/audits")
@RequiredArgsConstructor
@Tag(name = "Platform Audits", description = "View platform RBAC audit trail")
public class PlatformAuditController {

    private final PlatformAuditService service;


    @RequirePermission(PlatformPermissions.AUDIT_READ)
    @Operation(
            summary = "list audits",
            description = "returns a paginated list of platform audit records."
    )
    @GetMapping
    public PageResponseDto<AuditResponse> getAll(
            @ModelAttribute PageRequestDto request
    ) {

        Pageable pageable =
                PageableUtils.from(request);

        return PageMapper.from(
                service.getAll(pageable)
        );
    }


    @RequirePermission(PlatformPermissions.AUDIT_READ)
    @Operation(
            summary = "get audits by request id",
            description = "returns a paginated list of platform audit records for a single request id."
    )
    @GetMapping("/request/{requestId}")
    public PageResponseDto<AuditResponse> getByRequestId(
            @PathVariable String requestId,
            @ModelAttribute PageRequestDto request
    ) {

        Pageable pageable =
                PageableUtils.from(request);

        return PageMapper.from(
                service.getByRequestId(
                        requestId,
                        pageable
                )
        );
    }
}