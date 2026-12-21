package com.breezystall.common.infrastructure.tenant;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class TenantContext {

    private final UUID tenantId;
    private final String slug;
    private final String databaseName;
}