package com.empik.catalog.product.api.dto;

import java.util.List;
import java.util.UUID;

public record AttributeWriteDto(UUID attributeDefinitionId, String code, List<ScalarValueDto> values) {
}
