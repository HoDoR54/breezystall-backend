package com.scm.platform.audit;

import com.scm.common.infrastructure.audit.AuditContext;
import com.scm.common.infrastructure.audit.AuditRecorder;
import com.scm.common.shared.type.UserType;
import com.scm.platform.audit.dto.req.CreateAuditRequest;
import com.scm.platform.audit.service.PlatformAuditService;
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