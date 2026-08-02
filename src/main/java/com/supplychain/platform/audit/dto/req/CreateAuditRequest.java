package com.supplychain.platform.audit.dto.req;

import lombok.Builder;
import java.util.UUID;

@Builder
public record CreateAuditRequest(

        String requestId,

        UUID userId,

        String action,

        String resource,

        UUID entityId,

        String description,

        boolean success,

        String ipAddress,

        String userAgent,

        String metadata

) {}