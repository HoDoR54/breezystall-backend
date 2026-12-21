package com.breezystall.platform.audit.dto.res;

import lombok.Builder;

import java.util.List;

@Builder
public record AuditRequestGroupResponse(

        String requestId,

        List<AuditResponse> items

) {}
