package com.breezystall.common.shared.web.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.time.Instant;

/**
 * Uniform payload for non-paginated 2xx API responses, wrapping every
 * controller return value that is not already an envelope ({@link ApiResponse},
 * {@link ErrorResponse}) or a paginated body
 * ({link com.breezystall.common.shared.web.pagination.PageResponseDto}).
 * Carries the same four fields as {@link ApiResponse}; {@code message} is
 * omitted when absent.
 */
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DataResponseDto<T>(

        boolean success,

        String message,

        T data,

        Instant timestamp

) {

    public static <T> DataResponseDto<T> from(T data) {
        return DataResponseDto.<T>builder()
                .success(true)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }
}
