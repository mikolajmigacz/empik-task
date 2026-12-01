package com.empik.catalog.product.api.dto;

import com.empik.catalog.product.domain.EavRow;
import com.empik.catalog.product.domain.Product;
import com.empik.catalog.product.domain.ProductDetail;
import com.empik.catalog.product.domain.ProductStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String ean,
        String name,
        UUID categoryId,
        String categoryPathLabel,
        ProductStatus status,
        int completenessFilled,
        int completenessTotal,
        Instant updatedAt,
        int version,
        List<AttributeResponseDto> attributes) {

    public static ProductResponse from(ProductDetail d) {
        Product p = d.product();
        Map<UUID, List<ScalarValueDto>> valuesByDef = new LinkedHashMap<>();
        for (EavRow r : d.rows()) {
            valuesByDef
                    .computeIfAbsent(r.attributeDefinitionId(), k -> new ArrayList<>())
                    .add(ScalarValueDto.from(r, d.labelByDictionaryValueId()));
        }
        List<AttributeResponseDto> attributes = valuesByDef.entrySet().stream()
                .map(e -> new AttributeResponseDto(
                        e.getKey(), d.codeByDefinitionId().get(e.getKey()), e.getValue()))
                .toList();
        return new ProductResponse(
                p.id(),
                p.ean(),
                p.name(),
                p.categoryId(),
                p.categoryPathLabel(),
                p.status(),
                p.completenessFilled(),
                p.completenessTotal(),
                p.updatedAt(),
                p.version(),
                attributes);
    }
}
