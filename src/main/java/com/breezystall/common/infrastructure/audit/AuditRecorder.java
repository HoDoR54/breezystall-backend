package com.breezystall.common.infrastructure.audit;

import com.breezystall.common.shared.type.UserType;

public interface AuditRecorder {

    UserType supports();

    void record(AuditContext context);
}