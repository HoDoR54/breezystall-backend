package com.breezystall.common.shared.exception;

public class BadRequestException extends BusinessException {

    public BadRequestException(String message, String errorCode) {
        super(message, errorCode);
    }

    public BadRequestException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }
}