package com.supplychain.tenant.rbac.dto.res;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class TenantRoleResponse {

    private UUID id;

    private String name;

    private String description;

    private boolean system;

    private boolean active;

    private List<TenantPermissionResponse> permissions;

    private Instant createdAt;

    private Instant updatedAt;
}
