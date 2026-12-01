package com.empik.catalog.product.api.dto;

import java.util.List;
import java.util.UUID;

public record AttributeResponseDto(UUID attributeDefinitionId, String code, List<ScalarValueDto> values) {
}
