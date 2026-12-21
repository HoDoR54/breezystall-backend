package com.breezystall.tenant.auth.dto.req;

import lombok.Getter;
import lombok.Setter;

/**
 * Body for {@code /two-factor/request}. Empty during authenticated
 * enrollment; carries the slug + pending token during the unauthenticated
 * login challenge.
 */
@Getter
@Setter
public class TenantTwoFactorRequestBody {

    private String tenantSlug;

    private String twoFactorToken;
}
