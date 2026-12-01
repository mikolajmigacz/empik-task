package com.empik.catalog.bulk.infrastructure;

import com.empik.catalog.bulk.domain.BulkErrorSample;
import com.empik.catalog.bulk.domain.BulkJob;
import com.empik.catalog.bulk.domain.BulkJobState;
import com.empik.catalog.bulk.domain.BulkRequest;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class BulkRepository {

    private static final int MAX_ERROR_SAMPLE = 50;

    private final JdbcClient jdbc;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper mapper;

    public BulkRepository(JdbcClient jdbc, JdbcTemplate jdbcTemplate, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.jdbcTemplate = jdbcTemplate;
        this.mapper = mapper;
    }

    public void insertPending(UUID id, Instant createdAt, BulkRequest request) {
        jdbc.sql("""
                        INSERT INTO bulk_job (id, state, created_at, request_json, processed, succeeded, failed, error_sample)
                        VALUES (:id, 'PENDING', :createdAt, CAST(:requestJson AS jsonb), 0, 0, 0, '[]'::jsonb)
                        """)
                .param("id", id)
                .param("createdAt", Timestamp.from(createdAt))
                .param("requestJson", toJson(request))
                .update();
    }

    public Optional<BulkJob> findById(UUID id) {
        return jdbc.sql("""
                        SELECT id, state, created_at, started_at, finished_at, request_json::text AS request_json,
                               total_estimate, processed, succeeded, failed, error_sample::text AS error_sample
                        FROM bulk_job WHERE id = :id
                        """)
                .param("id", id)
                .query(this::map)
                .optional();
    }

    public Optional<UUID> findOldestPendingId() {
        return jdbc.sql("SELECT id FROM bulk_job WHERE state = 'PENDING' ORDER BY created_at ASC LIMIT 1")
                .query((rs, n) -> rs.getObject("id", UUID.class))
                .optional();
    }

    public boolean claimPending(UUID id, Instant startedAt) {
        return jdbc.sql("UPDATE bulk_job SET state = 'RUNNING', started_at = :startedAt"
                                + " WHERE id = :id AND state = 'PENDING'")
                        .param("id", id)
                        .param("startedAt", Timestamp.from(startedAt))
                        .update()
                == 1;
    }

    public void setTotalEstimate(UUID id, int total) {
        jdbc.sql("UPDATE bulk_job SET total_estimate = :total WHERE id = :id")
                .param("id", id)
                .param("total", total)
                .update();
    }

    public void recordSuccess(UUID id) {
        jdbc.sql("UPDATE bulk_job SET processed = processed + 1, succeeded = succeeded + 1 WHERE id = :id")
                .param("id", id)
                .update();
    }

    public void recordFailure(UUID id, UUID productId, String errorCode) {
        jdbc.sql("""
                        UPDATE bulk_job
                        SET processed = processed + 1,
                            failed = failed + 1,
                            error_sample = CASE WHEN jsonb_array_length(error_sample) < :max
                                THEN error_sample || CAST(:entry AS jsonb) ELSE error_sample END
                        WHERE id = :id
                        """)
                .param("id", id)
                .param("max", MAX_ERROR_SAMPLE)
                .param("entry", toJson(new BulkErrorSample(productId, errorCode)))
                .update();
    }

    public void finish(UUID id, BulkJobState terminalState, Instant finishedAt) {
        jdbc.sql("UPDATE bulk_job SET state = :state, finished_at = :finishedAt WHERE id = :id AND state = 'RUNNING'")
                .param("id", id)
                .param("state", terminalState.name())
                .param("finishedAt", Timestamp.from(finishedAt))
                .update();
    }

    /** RUNNING jobs started before {@code before} are considered abandoned and marked FAILED. */
    public int reclaimStuck(Instant before, Instant finishedAt) {
        return jdbc.sql("UPDATE bulk_job SET state = 'FAILED', finished_at = :finishedAt"
                        + " WHERE state = 'RUNNING' AND started_at < :before")
                .param("before", Timestamp.from(before))
                .param("finishedAt", Timestamp.from(finishedAt))
                .update();
    }

    /** Freezes membership; ids that no longer exist as products are skipped. */
    public void insertItems(UUID jobId, Collection<UUID> productIds) {
        if (productIds.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate(
                "INSERT INTO bulk_job_item (job_id, product_id, state)"
                        + " SELECT ?, p.id, 'PENDING' FROM product p WHERE p.id = ? ON CONFLICT DO NOTHING",
                List.copyOf(productIds),
                1000,
                (ps, productId) -> {
                    ps.setObject(1, jobId);
                    ps.setObject(2, productId);
                });
    }

    public int countItems(UUID jobId) {
        return jdbc.sql("SELECT count(*) FROM bulk_job_item WHERE job_id = :jobId")
                .param("jobId", jobId)
                .query(Integer.class)
                .single();
    }

    public List<UUID> findPendingProductIds(UUID jobId, int limit) {
        return jdbc.sql("SELECT product_id FROM bulk_job_item WHERE job_id = :jobId AND state = 'PENDING'"
                        + " ORDER BY product_id LIMIT :limit")
                .param("jobId", jobId)
                .param("limit", limit)
                .query((rs, n) -> rs.getObject("product_id", UUID.class))
                .list();
    }

    public void markItem(UUID jobId, UUID productId, boolean succeeded, String errorCode) {
        jdbc.sql("UPDATE bulk_job_item SET state = :state, error_code = :errorCode"
                        + " WHERE job_id = :jobId AND product_id = :productId")
                .param("jobId", jobId)
                .param("productId", productId)
                .param("state", succeeded ? "SUCCEEDED" : "FAILED")
                .param("errorCode", errorCode)
                .update();
    }

    private BulkJob map(ResultSet rs, int row) throws SQLException {
        Timestamp started = rs.getTimestamp("started_at");
        Timestamp finished = rs.getTimestamp("finished_at");
        return new BulkJob(
                rs.getObject("id", UUID.class),
                BulkJobState.valueOf(rs.getString("state")),
                rs.getTimestamp("created_at").toInstant(),
                started == null ? null : started.toInstant(),
                finished == null ? null : finished.toInstant(),
                fromJson(rs.getString("request_json"), new TypeReference<BulkRequest>() {}),
                rs.getObject("total_estimate", Integer.class),
                rs.getInt("processed"),
                rs.getInt("succeeded"),
                rs.getInt("failed"),
                fromJson(rs.getString("error_sample"), new TypeReference<List<BulkErrorSample>>() {}));
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private <T> T fromJson(String json, TypeReference<T> type) {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
