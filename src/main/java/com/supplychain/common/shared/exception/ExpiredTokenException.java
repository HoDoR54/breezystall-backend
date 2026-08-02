package com.supplychain.common.shared.exception;

public class ExpiredTokenException extends UnauthorizedException {

    public ExpiredTokenException(String message, String errorCode) {
        super(message, errorCode);
    }

    public ExpiredTokenException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }
}