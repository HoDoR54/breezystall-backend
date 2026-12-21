package com.breezystall.platform.audit.dto.res;

import lombok.Builder;
import java.time.Instant;
import java.util.UUID;

@Builder
public record AuditResponse(

        UUID id,

        String requestId,

        UUID userId,

        String action,

        String resource,

        UUID entityId,

        String description,

        boolean success,

        String ipAddress,

        String userAgent,

        String metadata,

        Instant createdAt

) {}