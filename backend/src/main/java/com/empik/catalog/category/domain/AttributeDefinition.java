package com.empik.catalog.category.domain;

import java.util.UUID;

public record AttributeDefinition(
        UUID id,
        UUID ownerCategoryId,
        String code,
        String name,
        AttributeType type,
        boolean required,
        boolean multiValue,
        UUID dictionaryId) {
}
