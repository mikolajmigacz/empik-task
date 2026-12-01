package com.empik.catalog.bulk.api;

import com.empik.catalog.bulk.api.dto.BulkJobEnqueueRequest;
import com.empik.catalog.bulk.api.dto.BulkJobEnqueueResponse;
import com.empik.catalog.bulk.api.dto.BulkJobStatusResponse;
import com.empik.catalog.bulk.application.BulkService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bulk-jobs")
public class BulkJobController {

    private final BulkService bulk;

    public BulkJobController(BulkService bulk) {
        this.bulk = bulk;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public BulkJobEnqueueResponse enqueue(@RequestBody BulkJobEnqueueRequest body) {
        var result = bulk.enqueue(
                body.productIds(),
                body.filterSnapshot(),
                body.attributeDefinitionId(),
                body.dictionaryValueId(),
                body.dictionaryValueIds());
        return new BulkJobEnqueueResponse(result.id(), result.state());
    }

    @GetMapping("/{id}")
    public BulkJobStatusResponse status(@PathVariable UUID id) {
        return BulkJobStatusResponse.from(bulk.get(id));
    }
}
