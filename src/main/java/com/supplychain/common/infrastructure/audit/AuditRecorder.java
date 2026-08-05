package com.supplychain.common.infrastructure.audit;

import com.supplychain.common.shared.type.UserType;

public interface AuditRecorder {

    UserType supports();

    void record(AuditContext context);
}