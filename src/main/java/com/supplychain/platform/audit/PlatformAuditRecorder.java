package com.supplychain.platform.audit;

import com.supplychain.common.infrastructure.audit.AuditContext;
import com.supplychain.common.infrastructure.audit.AuditRecorder;
import com.supplychain.common.shared.type.UserType;
import com.supplychain.platform.audit.dto.req.CreateAuditRequest;
import com.supplychain.platform.audit.service.PlatformAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class PlatformAuditRecorder implements AuditRecorder {

    private final PlatformAuditService service;

    @Override
    public UserType supports() {
        return UserType.PLATFORM;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditContext context) {
        service.create(CreateAuditRequest.builder()
                .requestId(context.requestId())
                .userId(context.userId())
                .action(context.action())
                .resource(context.resource())
                .entityId(context.entityId())
                .description(context.description())
                .success(context.success())
                .ipAddress(context.ipAddress())
                .userAgent(context.userAgent())
                .metadata(context.metadata())
                .build());
    }
}