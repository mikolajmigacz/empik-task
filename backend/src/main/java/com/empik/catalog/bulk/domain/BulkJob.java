package com.empik.catalog.bulk.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BulkJob(
        UUID id,
        BulkJobState state,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        BulkRequest request,
        Integer totalEstimate,
        int processed,
        int succeeded,
        int failed,
        List<BulkErrorSample> errorSample) {
}
