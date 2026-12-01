package com.empik.catalog.product.domain;

import java.time.Instant;
import java.util.UUID;

public record Product(
        UUID id,
        String ean,
        String name,
        UUID categoryId,
        ProductStatus status,
        Instant updatedAt,
        int version,
        String categoryPathLabel,
        int completenessFilled,
        int completenessTotal) {
}
