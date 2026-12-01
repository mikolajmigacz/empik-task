package com.empik.catalog.bulk.domain;

import java.util.UUID;

public record BulkErrorSample(UUID productId, String errorCode) {
}
