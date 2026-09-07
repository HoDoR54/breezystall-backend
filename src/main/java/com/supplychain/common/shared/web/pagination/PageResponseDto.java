package com.supplychain.common.shared.web.pagination;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

/**
 * Uniform payload for paginated 2xx API responses. Carries the same
 * envelope fields as ApiResponse (success, message, data, timestamp) with
 * the paging details nested under {@code pageMetadata}; {@code message}
 * is omitted when absent.
 */
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PageResponseDto<T>(

        boolean success,

        String message,

        List<T> data,

        Instant timestamp,

        PageMetadataDto pageMetadata

) {

    @Builder
    public record PageMetadataDto(

            int page,

            int size,

            long totalElements,

            int totalPages,

            boolean first,

            boolean last,

            boolean empty

    ) {
    }
}
