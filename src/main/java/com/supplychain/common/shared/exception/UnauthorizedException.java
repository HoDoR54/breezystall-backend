package com.supplychain.common.shared.exception;

public class UnauthorizedException extends BaseException {

    public UnauthorizedException(String message, String errorCode) {
        super(message, errorCode);
    }

    public UnauthorizedException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }
}