package com.breezystall.platform.demo.controller;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.security.authorization.RequirePermission;
import com.breezystall.common.shared.web.ApiPath;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.demo.dto.res.DemoRequestApprovalResponse;
import com.breezystall.platform.demo.dto.res.DemoRequestResponse;
import com.breezystall.platform.demo.service.DemoRequestService;
import com.breezystall.platform.rbac.PlatformPermissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(ApiPath.API_V1 + "/platform/demo-requests")
@RequiredArgsConstructor
@Tag(
        name = "Demo Requests",
        description = "Review demo requests submitted from the landing page"
)
public class DemoRequestController {

    private final DemoRequestService demoRequestService;


    @RequirePermission(PlatformPermissions.DEMO_REQUEST_READ)
    @Operation(
            summary = "list demo requests",
            description = "returns a paginated list of demo requests."
    )
    @GetMapping
    public PageResponseDto<DemoRequestResponse> findAll(
            @ModelAttribute PageRequestDto pageRequest
    ) {

        return demoRequestService.getAll(pageRequest);
    }


    @RequirePermission(PlatformPermissions.DEMO_REQUEST_READ)
    @Operation(
            summary = "count pending demo requests",
            description = "returns the number of demo requests awaiting review."
    )
    @GetMapping("/pending-count")
    public long pendingCount() {

        return demoRequestService.pendingCount();
    }


    @RequirePermission(PlatformPermissions.DEMO_REQUEST_APPROVE)
    @Operation(
            summary = "approve a demo request",
            description = "provisions a tenant workspace and owner account, then emails the credentials. Returns the generated temporary password."
    )
    @Audit(
            action = "APPROVE",
            resource = "DEMO_REQUEST",
            description = "Approve a demo request",
            entityId = "#id"
    )
    @PostMapping("/{id}/approve")
    public DemoRequestApprovalResponse approve(
            @PathVariable UUID id
    ) {

        return demoRequestService.approve(id);
    }


    @RequirePermission(PlatformPermissions.DEMO_REQUEST_REJECT)
    @Operation(
            summary = "reject a demo request",
            description = "marks a pending demo request as rejected and emails the requester."
    )
    @Audit(
            action = "REJECT",
            resource = "DEMO_REQUEST",
            description = "Reject a demo request",
            entityId = "#id"
    )
    @PostMapping("/{id}/reject")
    public DemoRequestResponse reject(
            @PathVariable UUID id
    ) {

        return demoRequestService.reject(id);
    }
}
