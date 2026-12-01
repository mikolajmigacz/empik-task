package com.empik.catalog.bulk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.empik.catalog.PostgresIT;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class BulkJobsIT extends PostgresIT {

    private UUID insertProduct(String ean, boolean active, int filled) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO product (id, ean, name, category_id, status, updated_at, version,
                                     category_path_label, completeness_filled, completeness_total)
                VALUES (?, ?, 'P', ?, ?, now(), 0, 'Root', ?, 2)
                """, id, ean, ROOT, active ? "ACTIVE" : "DRAFT", filled);
        return id;
    }

    private String awaitFinished(String jobId) throws Exception {
        for (int i = 0; i < 100; i++) {
            String json = mvc.perform(get("/api/bulk-jobs/" + jobId)).andReturn().getResponse().getContentAsString();
            String state = JsonPath.read(json, "$.state");
            if (state.equals("COMPLETED") || state.equals("FAILED")) {
                return json;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("bulk job did not finish");
    }

    @Test
    void appliesDictionaryValueAndReportsPerItemFailures() throws Exception {
        UUID draft = insertProduct("201", false, 1);
        // ACTIVE without required title → ACTIVE_INCOMPLETE
        UUID incompleteActive = insertProduct("202", true, 1);

        String body = """
                {"productIds":["%s","%s"],"attributeDefinitionId":"%s","dictionaryValueId":"%s"}
                """.formatted(draft, incompleteActive, PUBLISHER, ZNAK);
        String accepted = mvc.perform(post("/api/bulk-jobs").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.state").value("PENDING"))
                .andReturn().getResponse().getContentAsString();

        String done = awaitFinished(JsonPath.read(accepted, "$.id"));
        assertEquals("COMPLETED", JsonPath.read(done, "$.state"));
        assertEquals(2, (int) JsonPath.read(done, "$.totalEstimate"));
        assertEquals(1, (int) JsonPath.read(done, "$.succeeded"));
        assertEquals(1, (int) JsonPath.read(done, "$.failed"));
        assertEquals("ACTIVE_INCOMPLETE", JsonPath.read(done, "$.errorSample[0].errorCode"));
    }

    @Test
    void rejectsMissingTargetAndNonDictionaryAttributes() throws Exception {
        mvc.perform(post("/api/bulk-jobs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attributeDefinitionId\":\"%s\",\"dictionaryValueId\":\"%s\"}".formatted(PUBLISHER, ZNAK)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/bulk-jobs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productIds\":[],\"attributeDefinitionId\":\"%s\",\"dictionaryValueId\":\"%s\"}"
                                .formatted(TITLE, ZNAK)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BULK_ATTR_TYPE_UNSUPPORTED"));
    }

    @Test
    void freezesMembershipFromFilterSnapshot() throws Exception {
        UUID match = insertProduct("203", false, 1);
        insertProduct("204", true, 2); // ACTIVE — outside DRAFT snapshot

        String body = """
                {"filterSnapshot":{"status":"DRAFT"},"attributeDefinitionId":"%s","dictionaryValueId":"%s"}
                """.formatted(PUBLISHER, ZNAK);
        String accepted = mvc.perform(post("/api/bulk-jobs").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        String done = awaitFinished(JsonPath.read(accepted, "$.id"));
        assertEquals("COMPLETED", JsonPath.read(done, "$.state"));
        assertEquals(1, (int) JsonPath.read(done, "$.totalEstimate"));
        assertEquals(1, (int) JsonPath.read(done, "$.succeeded"));
        assertEquals(0, (int) JsonPath.read(done, "$.failed"));

        Integer applied = jdbc.queryForObject(
                """
                SELECT count(*) FROM product_attribute_value
                WHERE product_id = ? AND attribute_definition_id = ? AND dictionary_value_id = ?
                """,
                Integer.class,
                match,
                PUBLISHER,
                ZNAK);
        assertEquals(1, applied);
    }
}
