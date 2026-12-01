package com.empik.catalog.product.api.dto;

import com.empik.catalog.product.domain.Assignment;
import com.empik.catalog.product.domain.ProductCommand;
import com.empik.catalog.product.domain.ProductStatus;
import com.empik.catalog.shared.ApiException;
import java.util.List;
import java.util.UUID;

public record ProductWriteRequest(
        String ean,
        String name,
        UUID categoryId,
        ProductStatus status,
        Integer version,
        List<AttributeWriteDto> attributes) {

    public ProductCommand toCommand(boolean update) {
        if (attributes == null) {
            throw ApiException.required("attributes");
        }
        if (update && version == null) {
            throw ApiException.required("version");
        }
        String trimmedEan = ean == null ? "" : ean.trim();
        String trimmedName = name == null ? "" : name.trim();
        if (trimmedEan.isEmpty()) {
            throw ApiException.required("ean");
        }
        if (trimmedName.isEmpty()) {
            throw ApiException.required("name");
        }
        if (categoryId == null) {
            throw ApiException.required("categoryId");
        }
        if (status == null) {
            throw ApiException.required("status");
        }
        List<Assignment> assignments = attributes.stream()
                .map(a -> {
                    if (a.attributeDefinitionId() == null) {
                        throw ApiException.required("attributeDefinitionId");
                    }
                    List<ScalarValueDto> values = a.values() == null ? List.of() : a.values();
                    return new Assignment(
                            a.attributeDefinitionId(),
                            values.stream().map(ScalarValueDto::toValue).toList());
                })
                .toList();
        return new ProductCommand(trimmedEan, trimmedName, categoryId, status, assignments, update ? version : null);
    }
}
