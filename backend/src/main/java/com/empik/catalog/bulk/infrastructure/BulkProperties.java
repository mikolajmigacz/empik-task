package com.empik.catalog.bulk.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "catalog.bulk")
public record BulkProperties(
        @DefaultValue("200") int chunkSize,
        @DefaultValue("1000") long workerIntervalMs,
        @DefaultValue("5m") Duration stuckTimeout) {
}
