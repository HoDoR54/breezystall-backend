package com.breezystall.platform.audit.mapper;

import com.breezystall.platform.audit.dto.res.AuditResponse;
import com.breezystall.platform.audit.entity.PlatformAuditLog;
import org.springframework.stereotype.Component;

@Component
public class PlatformAuditMapper {


    public AuditResponse toResponse(
            PlatformAuditLog audit
    ) {

        return AuditResponse.builder()
                .id(audit.getId())
                .requestId(audit.getRequestId())
                .userId(audit.getUserId())
                .action(audit.getAction())
                .resource(audit.getResource())
                .entityId(audit.getEntityId())
                .description(audit.getDescription())
                .success(audit.isSuccess())
                .ipAddress(audit.getIpAddress())
                .userAgent(audit.getUserAgent())
                .metadata(audit.getMetadata())
                .createdAt(audit.getCreatedAt())
                .build();
    }
}