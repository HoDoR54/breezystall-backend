package com.breezystall.common.shared.web.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * Immutable, uniform error payload returned for every non-2xx response
 * produced by {@link GlobalExceptionHandler}. Keeping a single shape
 * across all error types (404, 409, 401, 403, 500, validation, ...) means
 * frontend/mobile clients only need one parser.
 * <p>
 * {@code validationErrors} is {@code null} (and, thanks to
 * {@code @JsonInclude}, omitted from the JSON entirely) for any error that
 * isn't a field-validation failure, keeping single-message error
 * responses clean.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /** UTC instant the error was produced. */
    private Instant timestamp;

    /** HTTP status code, e.g. 404. */
    private int status;

    /** HTTP reason phrase, e.g. "Not Found". */
    private String error;

    /** Human-readable message. Safe to display; never a raw stack trace or internal detail. */
    private String message;

    /** Request URI that triggered the error, e.g. "/api/users/123". */
    private String path;

    /** Machine-readable application error code, e.g. "USER_NOT_FOUND". */
    private String errorCode;

    /** Field -> message map, present only for validation failures. */
    private Map<String, String> validationErrors;
}