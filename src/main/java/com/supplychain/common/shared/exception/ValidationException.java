package com.supplychain.common.shared.exception;

import lombok.Getter;

import java.util.Collections;
import java.util.Map;

@Getter
public class ValidationException extends BaseException {

    /** Immutable map of field name -> validation error message. */
    private final Map<String, String> fieldErrors;

    public ValidationException(String message, String errorCode, Map<String, String> fieldErrors) {
        super(message, errorCode);
        this.fieldErrors = fieldErrors == null ? Collections.emptyMap() : Map.copyOf(fieldErrors);
    }
}