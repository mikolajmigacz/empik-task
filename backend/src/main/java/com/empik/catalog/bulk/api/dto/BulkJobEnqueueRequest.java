package com.empik.catalog.bulk.api.dto;

import com.empik.catalog.bulk.domain.FilterSnapshot;
import java.util.List;
import java.util.UUID;

public record BulkJobEnqueueRequest(
        List<UUID> productIds,
        FilterSnapshot filterSnapshot,
        UUID attributeDefinitionId,
        UUID dictionaryValueId,
        List<UUID> dictionaryValueIds) {
}
