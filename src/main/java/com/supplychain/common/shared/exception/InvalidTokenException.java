package com.supplychain.common.shared.exception;

public class InvalidTokenException extends UnauthorizedException {

    public InvalidTokenException(String message, String errorCode) {
        super(message, errorCode);
    }

    public InvalidTokenException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }
}