package com.empik.catalog.product.domain;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ProductDetail(
        Product product,
        List<EavRow> rows,
        Map<UUID, String> codeByDefinitionId,
        Map<UUID, String> labelByDictionaryValueId) {
}
