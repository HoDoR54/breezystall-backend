package com.breezystall.tenant.auth.dto.req;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantLoginRequest {

    /**
     * Identifies the tenant whose database holds the credentials. Tenant user
     * emails are only unique within a tenant, so the slug is required to know
     * which database to authenticate against.
     */
    @NotBlank(message = "Tenant slug is required")
    private String tenantSlug;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;
}
