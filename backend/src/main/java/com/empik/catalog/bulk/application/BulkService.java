package com.empik.catalog.bulk.application;

import com.empik.catalog.bulk.domain.BulkJob;
import com.empik.catalog.bulk.domain.BulkJobState;
import com.empik.catalog.bulk.domain.BulkRequest;
import com.empik.catalog.bulk.domain.FilterSnapshot;
import com.empik.catalog.bulk.infrastructure.BulkRepository;
import com.empik.catalog.category.domain.AttributeType;
import com.empik.catalog.category.infrastructure.AttributeRepository;
import com.empik.catalog.product.application.ProductFilterFactory;
import com.empik.catalog.product.application.ProductQueryService;
import com.empik.catalog.product.domain.ProductFilter;
import com.empik.catalog.shared.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Bulk job intake (validation + enqueue), status lookup, and membership freezing. MVP: DICTIONARY attributes only. */
@Service
public class BulkService {

    private final BulkRepository bulk;
    private final AttributeRepository attributes;
    private final ProductQueryService productQueries;

    public BulkService(BulkRepository bulk, AttributeRepository attributes, ProductQueryService productQueries) {
        this.bulk = bulk;
        this.attributes = attributes;
        this.productQueries = productQueries;
    }

    public record Enqueued(UUID id, BulkJobState state) {}

    @Transactional
    public Enqueued enqueue(
            List<UUID> productIds,
            FilterSnapshot filterSnapshot,
            UUID attributeDefinitionId,
            UUID dictionaryValueId,
            List<UUID> dictionaryValueIds) {
        if ((productIds != null) == (filterSnapshot != null)) {
            throw ApiException.validation(
                    "Exactly one of productIds or filterSnapshot is required",
                    "productIds",
                    "VALIDATION",
                    "Provide exactly one of productIds or filterSnapshot");
        }
        List<UUID> raw = dictionaryValueIds != null
                ? dictionaryValueIds
                : dictionaryValueId != null ? List.of(dictionaryValueId) : List.<UUID>of();
        List<UUID> valueIds = raw.stream().distinct().toList();
        if (valueIds.isEmpty()) {
            throw ApiException.validation(
                    "dictionaryValueId or dictionaryValueIds is required",
                    "dictionaryValueIds",
                    "VALIDATION",
                    "At least one dictionary value id is required");
        }
        if (attributeDefinitionId == null) {
            throw ApiException.required("attributeDefinitionId");
        }
        var def = attributes.findById(attributeDefinitionId)
                .orElseThrow(() -> ApiException.notFound("Attribute definition not found: " + attributeDefinitionId));
        if (def.type() != AttributeType.DICTIONARY) {
            throw ApiException.bulkAttrTypeUnsupported(attributeDefinitionId);
        }

        UUID id = UUID.randomUUID();
        bulk.insertPending(
                id,
                Instant.now(),
                new BulkRequest(attributeDefinitionId, valueIds, productIds, filterSnapshot));
        return new Enqueued(id, BulkJobState.PENDING);
    }

    public BulkJob get(UUID id) {
        return bulk.findById(id).orElseThrow(() -> ApiException.notFound("Bulk job not found: " + id));
    }

    /** Resolves the target products once and stores them as bulk_job_item rows (frozen membership). */
    @Transactional
    public void freezeMembership(UUID jobId, BulkRequest request) {
        List<UUID> ids;
        if (request.productIds() != null) {
            ids = request.productIds().stream().distinct().toList();
        } else if (request.filterSnapshot() != null) {
            FilterSnapshot s = request.filterSnapshot();
            ProductFilter filter = ProductFilterFactory.normalize(
                    s.q(),
                    s.categoryId(),
                    s.status(),
                    s.attrId(),
                    s.dictValueId(),
                    s.sort(),
                    s.order(),
                    0,
                    ProductFilterFactory.MAX_PAGE_SIZE);
            ids = productQueries.findIds(filter);
        } else {
            ids = List.of();
        }
        bulk.insertItems(jobId, ids);
        bulk.setTotalEstimate(jobId, bulk.countItems(jobId));
    }
}
