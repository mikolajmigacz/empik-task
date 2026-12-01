package com.empik.catalog.bulk.domain;

import com.empik.catalog.product.domain.ProductStatus;
import java.util.UUID;

public record FilterSnapshot(
        String q,
        UUID categoryId,
        ProductStatus status,
        UUID attrId,
        UUID dictValueId,
        String sort,
        String order) {
}
