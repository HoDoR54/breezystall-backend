package com.breezystall.tenant.auth.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantTokenRequest {

    /**
     * Identifies the tenant database holding the token, same as login —
     * refresh tokens are not stored in the master database.
     */
    @NotBlank(message = "Tenant slug is required")
    private String tenantSlug;

    @NotBlank(message = "Refresh token is required")
    private String refreshToken;
}
