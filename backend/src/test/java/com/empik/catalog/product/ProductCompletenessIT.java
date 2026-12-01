package com.empik.catalog.product;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.empik.catalog.PostgresIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ProductCompletenessIT extends PostgresIT {

    private String body(String ean, String status, String attributes, String version) {
        return """
                {"ean":"%s","name":"Book","categoryId":"%s","status":"%s"%s,"attributes":[%s]}
                """.formatted(ean, ROOT, status, version, attributes);
    }

    private static final String TITLE_ATTR = """
            {"attributeDefinitionId":"11111111-1111-1111-1111-111111111111","values":[{"text":"Kasacja"}]}""";
    private static final String PUBLISHER_ATTR = """
            {"attributeDefinitionId":"22222222-2222-2222-2222-222222222222","values":[{"dictionaryValueId":"ffffffff-ffff-ffff-ffff-ffffffffffff"}]}""";

    @Test
    void draftWithMissingRequiredIsStoredWithPartialCounters() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(body("111", "DRAFT", TITLE_ATTR, "")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.completenessFilled").value(1))
                .andExpect(jsonPath("$.completenessTotal").value(2))
                .andExpect(jsonPath("$.attributes[0].code").value("title"));
    }

    @Test
    void activeIncompleteIsRejectedWithMissingCodes() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(body("112", "ACTIVE", TITLE_ATTR, "")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ACTIVE_INCOMPLETE"))
                .andExpect(jsonPath("$.fields[0].name").value("publisher"));
    }

    @Test
    void activeCompleteIsAcceptedAndDuplicateEanConflicts() throws Exception {
        String ok = body("113", "ACTIVE", TITLE_ATTR + "," + PUBLISHER_ATTR, "");
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(ok))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.completenessFilled").value(2))
                .andExpect(jsonPath("$.attributes[?(@.code=='publisher')].values[0].dictionaryValue").value("Znak"));
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(ok))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CODE_CONFLICT"));
    }

    @Test
    void multiValueRejectedWhenDefinitionIsSingleValue() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(body(
                                "115",
                                "DRAFT",
                                """
                                {"attributeDefinitionId":"11111111-1111-1111-1111-111111111111","values":[{"text":"A"},{"text":"B"}]}
                                """,
                                "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.fields[0].code").value("MULTI_VALUE_NOT_ALLOWED"));
    }

    @Test
    void staleVersionReturnsOptimisticLockWithCurrentProduct() throws Exception {
        String created = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(body("114", "DRAFT", TITLE_ATTR, "")))
                .andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(created, "$.id");

        String update = body("114", "DRAFT", TITLE_ATTR, ",\"version\":0");
        mvc.perform(put("/api/products/" + id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));
        mvc.perform(put("/api/products/" + id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OPTIMISTIC_LOCK"))
                .andExpect(jsonPath("$.current.version").value(1));
    }
}
