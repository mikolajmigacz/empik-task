package com.empik.catalog.bulk.domain;

import java.util.List;
import java.util.UUID;

public record BulkRequest(
        UUID attributeDefinitionId,
        List<UUID> dictionaryValueIds,
        List<UUID> productIds,
        FilterSnapshot filterSnapshot) {
}
