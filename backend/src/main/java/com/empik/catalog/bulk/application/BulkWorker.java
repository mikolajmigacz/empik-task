package com.empik.catalog.bulk.application;

import com.empik.catalog.bulk.domain.BulkJob;
import com.empik.catalog.bulk.domain.BulkJobState;
import com.empik.catalog.bulk.infrastructure.BulkProperties;
import com.empik.catalog.bulk.infrastructure.BulkRepository;
import com.empik.catalog.product.application.ProductService;
import com.empik.catalog.product.domain.AttributeValue;
import com.empik.catalog.shared.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Polls for PENDING bulk jobs, freezes membership, and applies the value chunk by chunk. */
@Component
@Profile("!seed")
public class BulkWorker {

    private static final Logger log = LoggerFactory.getLogger(BulkWorker.class);

    private final BulkRepository bulk;
    private final BulkService bulkService;
    private final ProductService productService;
    private final BulkProperties properties;

    public BulkWorker(
            BulkRepository bulk,
            BulkService bulkService,
            ProductService productService,
            BulkProperties properties) {
        this.bulk = bulk;
        this.bulkService = bulkService;
        this.productService = productService;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${catalog.bulk.worker-interval-ms:1000}")
    public void tick() {
        Instant now = Instant.now();
        reclaimStuck(now);

        UUID jobId = bulk.findOldestPendingId().orElse(null);
        if (jobId == null || !bulk.claimPending(jobId, now)) {
            return;
        }
        try {
            run(jobId);
        } catch (Exception e) {
            log.error("Bulk job {} failed", jobId, e);
            bulk.finish(jobId, BulkJobState.FAILED, Instant.now());
        }
    }

    /** RUNNING jobs older than the stuck timeout (crashed worker) are marked FAILED. */
    public void reclaimStuck(Instant now) {
        bulk.reclaimStuck(now.minus(properties.stuckTimeout()), now);
    }

    private void run(UUID jobId) {
        BulkJob job = bulk.findById(jobId).orElse(null);
        if (job == null || job.state() != BulkJobState.RUNNING) {
            return;
        }
        if (job.totalEstimate() == null) {
            bulkService.freezeMembership(jobId, job.request());
        }
        List<AttributeValue> values = job.request().dictionaryValueIds().stream()
                .<AttributeValue>map(AttributeValue.Dictionary::new)
                .toList();

        List<UUID> chunk;
        while (!(chunk = bulk.findPendingProductIds(jobId, properties.chunkSize())).isEmpty()) {
            for (UUID productId : chunk) {
                processItem(jobId, productId, job.request().attributeDefinitionId(), values);
            }
        }
        bulk.finish(jobId, BulkJobState.COMPLETED, Instant.now());
    }

    private void processItem(UUID jobId, UUID productId, UUID attributeDefinitionId, List<AttributeValue> values) {
        try {
            productService.setAttributeValue(productId, attributeDefinitionId, values);
            bulk.markItem(jobId, productId, true, null);
            bulk.recordSuccess(jobId);
        } catch (ApiException e) {
            fail(jobId, productId, e.code());
        } catch (Exception e) {
            log.warn("Unexpected error processing product {} in job {}", productId, jobId, e);
            fail(jobId, productId, "INTERNAL");
        }
    }

    private void fail(UUID jobId, UUID productId, String errorCode) {
        bulk.markItem(jobId, productId, false, errorCode);
        bulk.recordFailure(jobId, productId, errorCode);
    }
}
