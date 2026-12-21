package com.breezystall.common.shared.util;

import com.breezystall.common.shared.web.pagination.PageResponseDto;
import org.springframework.data.domain.Page;

import java.time.Instant;

public final class PageMapper {

    private PageMapper() {
    }

    public static <T> PageResponseDto<T> from(Page<T> page) {

        return PageResponseDto.<T>builder()
                .success(true)
                .data(page.getContent())
                .timestamp(Instant.now())
                .pageMetadata(PageResponseDto.PageMetadataDto.builder()
                        .page(page.getNumber())
                        .size(page.getSize())
                        .totalElements(page.getTotalElements())
                        .totalPages(page.getTotalPages())
                        .first(page.isFirst())
                        .last(page.isLast())
                        .empty(page.isEmpty())
                        .build())
                .build();
    }
}
