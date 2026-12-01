package com.empik.catalog.product.api.dto;

import com.empik.catalog.product.domain.Product;
import com.empik.catalog.product.domain.ProductStatus;
import java.time.Instant;
import java.util.UUID;

public record ProductListItem(
        UUID id,
        String ean,
        String name,
        UUID categoryId,
        String categoryPathLabel,
        ProductStatus status,
        int completenessFilled,
        int completenessTotal,
        Instant updatedAt,
        int version) {

    public static ProductListItem from(Product p) {
        return new ProductListItem(
                p.id(),
                p.ean(),
                p.name(),
                p.categoryId(),
                p.categoryPathLabel(),
                p.status(),
                p.completenessFilled(),
                p.completenessTotal(),
                p.updatedAt(),
                p.version());
    }
}
