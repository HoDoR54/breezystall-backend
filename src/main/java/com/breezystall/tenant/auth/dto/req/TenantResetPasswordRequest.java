package com.breezystall.tenant.auth.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantResetPasswordRequest {

    @NotBlank(message = "Tenant slug is required")
    private String tenantSlug;

    @NotBlank(message = "Reset token is required")
    private String token;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    @Size(max = 255, message = "Password must not exceed 255 characters")
    private String newPassword;
}
