package com.supplychain.common.shared.exception;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message, String errorCode) {
        super(message, errorCode);
    }

    public ResourceNotFoundException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }

    public static ResourceNotFoundException of(String resourceName, Object identifier, String errorCode) {
        return new ResourceNotFoundException(
                "%s not found with identifier: %s".formatted(resourceName, identifier),
                errorCode
        );
    }
}