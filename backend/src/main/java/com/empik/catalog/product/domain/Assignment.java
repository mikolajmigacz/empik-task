package com.empik.catalog.product.domain;

import java.util.List;
import java.util.UUID;

public record Assignment(UUID attributeDefinitionId, List<AttributeValue> values) {
}
