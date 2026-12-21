package com.breezystall.platform.audit.dto.req;

import java.time.Instant;

/**
 * Optional filters for the audit log listing. Every field is nullable —
 * null means "no filter on this dimension".
 */
public record AuditFilter(
        String requestId,
        Boolean success,
        String resource,
        Instant dateFrom,
        Instant dateTo,
        String search
) {

    public static AuditFilter none() {
        return new AuditFilter(null, null, null, null, null, null);
    }
}
