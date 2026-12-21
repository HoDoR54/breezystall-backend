package com.breezystall.tenant.provisioning;

import java.util.UUID;

/**
 * The root user created for a new tenant, together with the temporary password
 * that was generated for it. The password is never persisted in clear text, so
 * this is the only chance to hand it over.
 */
public record ProvisionedRootUser(

        UUID id,

        String email,

        String temporaryPassword
) {}
