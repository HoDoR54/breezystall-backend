package com.breezystall.platform.audit.controller;

import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.common.shared.util.PageableUtils;
import com.breezystall.platform.audit.dto.req.AuditFilter;
import com.breezystall.platform.audit.dto.res.AuditRequestGroupResponse;
import com.breezystall.platform.audit.dto.res.AuditResponse;
import com.breezystall.platform.audit.service.PlatformAuditService;
import com.breezystall.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/audits")
@RequiredArgsConstructor
@Tag(name = "Platform Audits", description = "View platform RBAC audit trail")
public class PlatformAuditController {

    private final PlatformAuditService service;


    @RequirePermission(PlatformPermissions.AUDIT_READ)
    @Operation(
            summary = "list audits",
            description = "returns a paginated list of audit request groups — "
                    + "one entry per request id containing all audit records "
                    + "for that request, ordered by latest activity. "
                    + "Optional filters: requestId, success, resource, "
                    + "dateFrom/dateTo (ISO-8601 instants), and a free-text "
                    + "search matching description, IP address, user ID, "
                    + "and metadata."
    )
    @GetMapping
    public PageResponseDto<AuditRequestGroupResponse> getAll(
            @ModelAttribute PageRequestDto request,
            @RequestParam(required = false) String requestId,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) String resource,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant dateFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant dateTo,
            @RequestParam(required = false) String search
    ) {

        Pageable pageable =
                PageableUtils.from(request);

        AuditFilter filter = new AuditFilter(
                requestId,
                success,
                resource,
                dateFrom,
                dateTo,
                search
        );

        return PageMapper.from(
                service.getAll(pageable, filter)
        );
    }


    @RequirePermission(PlatformPermissions.AUDIT_READ)
    @Operation(
            summary = "list distinct audit resources",
            description = "returns the sorted set of resource values present "
                    + "in the audit trail, for filter dropdowns."
    )
    @GetMapping("/resources")
    public List<String> getResources() {

        return service.getResources();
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
