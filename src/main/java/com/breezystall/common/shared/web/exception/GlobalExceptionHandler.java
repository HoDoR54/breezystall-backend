package com.breezystall.common.shared.web.exception;

import com.breezystall.common.shared.exception.*;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import com.breezystall.common.shared.web.response.ErrorResponse;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        ErrorResponse body = buildBody(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                "VALIDATION_ERROR",
                request,
                fieldErrors
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // VALIDATION

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            ValidationException ex, HttpServletRequest request) {

        ErrorResponse body = buildBody(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                ex.getErrorCode(),
                request,
                ex.getFieldErrors()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // BUSINESS LOGIC EXCEPTIONS
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {

        return respond(HttpStatus.NOT_FOUND, ex, request);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(
            DuplicateResourceException ex, HttpServletRequest request) {

        return respond(HttpStatus.CONFLICT, ex, request);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(
            BadRequestException ex, HttpServletRequest request) {

        return respond(HttpStatus.BAD_REQUEST, ex, request);
    }

    // default business exception when not handled explicitly
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException ex, HttpServletRequest request) {

        return respond(HttpStatus.BAD_REQUEST, ex, request);
    }

    // AUTH
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(
            UnauthorizedException ex, HttpServletRequest request) {

        log.warn("Unauthorized request [{}] {}: {}", ex.getErrorCode(), request.getRequestURI(), ex.getMessage());
        return respond(HttpStatus.UNAUTHORIZED, ex, request);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(
            ForbiddenException ex, HttpServletRequest request) {

        log.warn("Forbidden request [{}] {}: {}", ex.getErrorCode(), request.getRequestURI(), ex.getMessage());
        return respond(HttpStatus.FORBIDDEN, ex, request);
    }

    // Spring Security's authorization manager throws AccessDeniedException
    // (AuthorizationDeniedException) from the @RequirePermission interceptor —
    // outside the security filter chain, so it lands here, not in a 403 entry
    // point. Map it explicitly or every denied request becomes a 500.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {

        log.warn("Access denied [{}] {}: {}", "ACCESS_DENIED", request.getRequestURI(), ex.getMessage());
        ErrorResponse body = buildBody(
                HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action",
                "ACCESS_DENIED",
                request,
                null
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    // PERSISTENCE / DATA INTEGRITY
    // FK violations, unique violations and not-null violations surface as
    // DataIntegrityViolationException — either directly or wrapped in a
    // TransactionSystemException when they fail at commit time. Translate the
    // Postgres message into a status code + message a client can act on.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex, HttpServletRequest request) {

        return handleDataIntegrity(ex, request);
    }

    @ExceptionHandler(TransactionSystemException.class)
    public ResponseEntity<ErrorResponse> handleTransactionSystem(
            TransactionSystemException ex, HttpServletRequest request) {

        if (findCause(ex, DataIntegrityViolationException.class) != null) {
            return handleDataIntegrity(ex, request);
        }
        return handleGenericException(ex, request);
    }

    private ResponseEntity<ErrorResponse> handleDataIntegrity(
            Throwable ex, HttpServletRequest request) {

        String detail = NestedExceptionUtils.getMostSpecificCause(ex)
                .getMessage();
        String normalized = detail == null ? "" : detail.toLowerCase();

        if (normalized.contains("duplicate key")) {
            return respondData(
                    HttpStatus.CONFLICT,
                    "A record with the same unique value already exists",
                    "DUPLICATE_RESOURCE",
                    request
            );
        }
        if (normalized.contains("foreign key")) {
            return respondData(
                    HttpStatus.CONFLICT,
                    "This record is still referenced by other records and cannot be deleted or modified",
                    "RESOURCE_IN_USE",
                    request
            );
        }
        if (normalized.contains("not-null") || normalized.contains("null value")) {
            return respondData(
                    HttpStatus.BAD_REQUEST,
                    "A required field is missing a value",
                    "MISSING_REQUIRED_VALUE",
                    request
            );
        }

        log.warn("Data integrity violation [{}] {}: {}", "DATA_INTEGRITY_VIOLATION", request.getRequestURI(), detail);
        return respondData(
                HttpStatus.CONFLICT,
                "The operation could not be completed because it violates a data constraint",
                "DATA_INTEGRITY_VIOLATION",
                request
        );
    }

    private ResponseEntity<ErrorResponse> respondData(
            HttpStatus status, String message, String errorCode,
            HttpServletRequest request) {

        ErrorResponse body = buildBody(status, message, errorCode, request, null);
        return ResponseEntity.status(status).body(body);
    }

    private static <T extends Throwable> T findCause(
            Throwable ex, Class<T> type) {

        Throwable current = ex;
        while (current != null) {
            if (type.isInstance(current)) {
                return type.cast(current);
            }
            current = current.getCause();
        }
        return null;
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEntityNotFound(
            EntityNotFoundException ex, HttpServletRequest request) {

        return respondData(HttpStatus.NOT_FOUND, ex.getMessage(), "ENTITY_NOT_FOUND", request);
    }

    // REQUEST SHAPE
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException ex, HttpServletRequest request) {

        return respondData(
                HttpStatus.BAD_REQUEST,
                "File exceeds the maximum upload size",
                "FILE_TOO_LARGE",
                request
        );
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ErrorResponse> handleMultipart(
            MultipartException ex, HttpServletRequest request) {

        return respondData(
                HttpStatus.BAD_REQUEST,
                "The multipart request could not be parsed",
                "INVALID_MULTIPART_REQUEST",
                request
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMessageNotReadable(
            HttpMessageNotReadableException ex, HttpServletRequest request) {

        return respondData(
                HttpStatus.BAD_REQUEST,
                "Request body is missing or could not be parsed",
                "MALFORMED_REQUEST",
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {

        return respondData(
                HttpStatus.BAD_REQUEST,
                "Invalid value '" + ex.getValue() + "' for parameter '"
                        + ex.getName() + "'",
                "INVALID_PARAMETER",
                request
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException ex, HttpServletRequest request) {

        return respondData(
                HttpStatus.BAD_REQUEST,
                "Missing required parameter: " + ex.getParameterName(),
                "MISSING_PARAMETER",
                request
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {

        return respondData(
                HttpStatus.BAD_REQUEST,
                "Request validation failed: " + ex.getMessage(),
                "VALIDATION_ERROR",
                request
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest request) {

        return respondData(HttpStatus.BAD_REQUEST, ex.getMessage(), "BAD_REQUEST", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {

        return respondData(
                HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method " + ex.getMethod() + " is not supported for this endpoint",
                "METHOD_NOT_ALLOWED",
                request
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(
            NoResourceFoundException ex, HttpServletRequest request) {

        return respondData(HttpStatus.NOT_FOUND, "The requested resource was not found", "NOT_FOUND", request);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoHandler(
            NoHandlerFoundException ex, HttpServletRequest request) {

        return respondData(HttpStatus.NOT_FOUND, "The requested resource was not found", "NOT_FOUND", request);
    }

    // FALLBACKS
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ErrorResponse> handleBaseException(
            BaseException ex, HttpServletRequest request) {

        log.error("Unhandled custom exception type {} [{}]", ex.getClass().getSimpleName(), ex.getErrorCode(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, ex, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex, HttpServletRequest request) {

        log.error("Unexpected error while processing {} {}", request.getMethod(), request.getRequestURI(), ex);

        ErrorResponse body = buildBody(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please contact support if the problem persists.",
                "INTERNAL_SERVER_ERROR",
                request,
                null
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    // HELPERS
    private ResponseEntity<ErrorResponse> respond(
            HttpStatus status, BaseException ex, HttpServletRequest request) {

        ErrorResponse body = buildBody(status, ex.getMessage(), ex.getErrorCode(), request, null);
        return ResponseEntity.status(status).body(body);
    }

    private ErrorResponse buildBody(
            HttpStatus status,
            String message,
            String errorCode,
            HttpServletRequest request,
            Map<String, String> validationErrors) {

        return ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .errorCode(errorCode)
                .validationErrors(validationErrors)
                .build();
    }
}