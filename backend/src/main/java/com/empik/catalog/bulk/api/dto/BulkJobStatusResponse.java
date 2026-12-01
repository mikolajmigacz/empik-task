package com.empik.catalog.bulk.api.dto;

import com.empik.catalog.bulk.domain.BulkErrorSample;
import com.empik.catalog.bulk.domain.BulkJob;
import com.empik.catalog.bulk.domain.BulkJobState;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BulkJobStatusResponse(
        UUID id,
        BulkJobState state,
        int processed,
        int succeeded,
        int failed,
        Integer totalEstimate,
        List<BulkErrorSample> errorSample,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt) {

    public static BulkJobStatusResponse from(BulkJob j) {
        return new BulkJobStatusResponse(
                j.id(),
                j.state(),
                j.processed(),
                j.succeeded(),
                j.failed(),
                j.totalEstimate(),
                j.errorSample(),
                j.createdAt(),
                j.startedAt(),
                j.finishedAt());
    }
}
