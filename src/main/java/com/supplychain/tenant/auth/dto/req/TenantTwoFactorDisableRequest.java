package com.supplychain.tenant.auth.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantTwoFactorDisableRequest {

    /**
     * Disabling 2FA requires re-proving the password — a stolen access token
     * alone must not be able to strip the second factor.
     */
    @NotBlank(message = "Password is required")
    private String password;
}
