package com.breezystall.platform.demo.service;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.demo.dto.req.SubmitDemoRequest;
import com.breezystall.platform.demo.dto.res.DemoRequestApprovalResponse;
import com.breezystall.platform.demo.dto.res.DemoRequestResponse;

import java.util.UUID;

public interface DemoRequestService {

    DemoRequestResponse submit(SubmitDemoRequest request);

    PageResponseDto<DemoRequestResponse> getAll(PageRequestDto pageRequest);

    /** Number of demo requests still awaiting review. */
    long pendingCount();

    /**
     * Provisions a tenant workspace and ROOT owner account from the request,
     * marks it approved, and emails the generated credentials. Only pending
     * requests can be approved.
     */
    DemoRequestApprovalResponse approve(UUID id);

    /**
     * Marks a pending request as rejected and emails the requester. Only
     * pending requests can be rejected.
     */
    DemoRequestResponse reject(UUID id);
}
