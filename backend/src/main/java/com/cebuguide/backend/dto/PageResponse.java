package com.cebuguide.backend.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** One page of a list, with the numbers the React pager needs. "page" starts at 0. */
public record PageResponse<T>(List<T> items, int page, int pageSize, int totalPages, long totalItems) {

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(), page.getSize(),
                page.getTotalPages(), page.getTotalElements());
    }
}
