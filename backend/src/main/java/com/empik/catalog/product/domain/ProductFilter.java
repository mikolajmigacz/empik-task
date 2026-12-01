package com.empik.catalog.product.domain;

import java.util.UUID;

public record ProductFilter(
        String q,
        UUID categoryId,
        ProductStatus status,
        UUID attrId,
        UUID dictValueId,
        boolean sortByName,
        boolean ascending,
        int page,
        int size) {
}
