package com.breezystall.common.shared.util;

import com.breezystall.common.shared.web.pagination.PageRequestDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageableUtils {

    private PageableUtils() {
    }

    public static Pageable from(PageRequestDto request) {

        return PageRequest.of(
                request.getPage(),
                request.getSize(),
                Sort.by(
                        request.getDirection(),
                        request.getSortBy()
                )
        );
    }
}