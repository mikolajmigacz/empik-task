package com.empik.catalog.shared;

import java.util.List;
import java.util.function.Function;

public record Page<T>(List<T> content, int page, int size, long totalElements) {
    public <R> Page<R> map(Function<T, R> fn) {
        return new Page<>(content.stream().map(fn).toList(), page, size, totalElements);
    }
}
