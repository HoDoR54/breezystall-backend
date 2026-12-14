package com.supplychain.tenant.rbac.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class UpdateTenantRoleRequest {

    @NotBlank(message = "Role name is required")
    @Size(max = 100, message = "Role name must not exceed 100 characters")
    private String name;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    private Boolean active;

    /**
     * Replaces the role's permission set when present; {@code null} leaves
     * permissions untouched. Rejected on system roles.
     */
    private Set<UUID> permissionIds;
}
