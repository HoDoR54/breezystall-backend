package com.supplychain.common.shared.exception;

public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(String message, String errorCode) {
        super(message, errorCode);
    }

    public DuplicateResourceException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }

    /**
     * Convenience factory that produces a consistent "{field} already
     * exists: {value}" message.
     */
    public static DuplicateResourceException of(String fieldName, Object value, String errorCode) {
        return new DuplicateResourceException(
                "%s already exists: %s".formatted(fieldName, value),
                errorCode
        );
    }
}