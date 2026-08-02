package com.supplychain.common.shared.exception;

public class ForbiddenException extends BaseException {

    public ForbiddenException(String message, String errorCode) {
        super(message, errorCode);
    }

    public ForbiddenException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }
}