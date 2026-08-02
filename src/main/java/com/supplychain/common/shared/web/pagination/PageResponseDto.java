package com.supplychain.common.shared.web.pagination;

import lombok.Builder;

import java.util.List;

@Builder
public record PageResponseDto<T>(

        List<T> content,

        int page,

        int size,

        long totalElements,

        int totalPages,

        boolean first,

        boolean last,

        boolean empty

) {
}