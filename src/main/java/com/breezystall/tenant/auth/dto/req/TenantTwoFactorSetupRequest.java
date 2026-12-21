package com.breezystall.tenant.auth.dto.req;

import com.breezystall.tenant.user.enums.TwoFactorMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantTwoFactorSetupRequest {

    @NotNull(message = "Two-factor type is required")
    private TwoFactorMethod type;
}
