package com.breezystall.common.shared.exception;

public class TenantAccessException extends BusinessException {

    public TenantAccessException(String message, String errorCode) {
        super(message, errorCode);
    }

    public static TenantAccessException notActive(String slug, String status) {
        return new TenantAccessException(
                "Tenant '" + slug + "' is not active (status: " + status + ")",
                "TENANT_NOT_ACTIVE"
        );
    }
}