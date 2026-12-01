package com.empik.catalog.product.domain;

import java.util.List;
import java.util.UUID;

public record ProductCommand(
        String ean,
        String name,
        UUID categoryId,
        ProductStatus status,
        List<Assignment> attributes,
        Integer expectedVersion) {
}
