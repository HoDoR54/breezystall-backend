package com.supplychain.tenant.auth.dto.req;

import com.supplychain.tenant.user.enums.TwoFactorMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantTwoFactorSetupRequest {

    @NotNull(message = "Two-factor type is required")
    private TwoFactorMethod type;
}
