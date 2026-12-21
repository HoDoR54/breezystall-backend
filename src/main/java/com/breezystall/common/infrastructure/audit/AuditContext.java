package com.breezystall.common.infrastructure.audit;

import java.util.UUID;

public record AuditContext(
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