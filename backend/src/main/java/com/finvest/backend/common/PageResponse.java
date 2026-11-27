package com.finvest.backend.common;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public static <T> PageResponse<T> ofList(List<T> all, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 200));
        int from = Math.min(all.size(), Math.max(0, page) * safeSize);
        int to = Math.min(all.size(), from + safeSize);
        int pages = (int) Math.ceil(all.size() / (double) safeSize);
        return new PageResponse<>(all.subList(from, to), page, safeSize, all.size(), pages);
    }
}
