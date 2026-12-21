package com.breezystall.tenant.rbac.dto.res;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class TenantPermissionResponse {

    private UUID id;

    private String resource;

    private String action;

    private String key;

    private String description;
}
