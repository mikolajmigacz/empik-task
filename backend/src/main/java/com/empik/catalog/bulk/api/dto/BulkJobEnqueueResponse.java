package com.empik.catalog.bulk.api.dto;

import com.empik.catalog.bulk.domain.BulkJobState;
import java.util.UUID;

public record BulkJobEnqueueResponse(UUID id, BulkJobState state) {
}
