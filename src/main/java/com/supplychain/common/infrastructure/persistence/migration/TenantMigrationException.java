package com.supplychain.common.infrastructure.persistence.migration;

/**
 * Raised when a tenant database cannot be created or migrated. Kept out of the
 * {@code BaseException} hierarchy so it is not rendered as a client-facing
 * 4xx: a failure here is an operator problem, not a bad request.
 */
public class TenantMigrationException extends RuntimeException {

    public TenantMigrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
