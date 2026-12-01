package com.empik.catalog.product;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.empik.catalog.PostgresIT;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ProductCategoryChangeIT extends PostgresIT {

    private static final UUID CAT_A = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID CAT_B = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final UUID OTHER_DICT = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");
    private static final UUID PUBLISHER_B = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Test
    void keepByCodeSameDictionaryOnCategoryChange() throws Exception {
        jdbc.update(
                "INSERT INTO category (id, parent_id, name, path, path_label) VALUES (?, ?, 'Child', '/root/child', 'Root / Child')",
                CAT_A,
                ROOT);
        jdbc.update(
                """
                INSERT INTO attribute_definition (id, owner_category_id, code, name, type, required, multi_value, dictionary_id)
                VALUES (?, ?, 'tag', 'Tag', 'TEXT', false, false, NULL)
                """,
                UUID.fromString("44444444-4444-4444-4444-444444444444"),
                CAT_A);

        String created = mvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"ean":"301","name":"Book","categoryId":"%s","status":"DRAFT","attributes":[
                                  {"attributeDefinitionId":"%s","values":[{"text":"Kasacja"}]},
                                  {"attributeDefinitionId":"%s","values":[{"dictionaryValueId":"%s"}]}
                                ]}
                                """
                                        .formatted(ROOT, TITLE, PUBLISHER, ZNAK)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(created, "$.id");

        mvc.perform(put("/api/products/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"ean":"301","name":"Book","categoryId":"%s","status":"DRAFT","version":0,"attributes":[
                                  {"attributeDefinitionId":"%s","values":[{"text":"Kasacja"}]},
                                  {"attributeDefinitionId":"%s","values":[{"dictionaryValueId":"%s"}]}
                                ]}
                                """
                                        .formatted(CAT_A, TITLE, PUBLISHER, ZNAK)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(CAT_A.toString()))
                .andExpect(jsonPath("$.attributes[?(@.code=='title')].values[0].text").value("Kasacja"))
                .andExpect(jsonPath("$.attributes[?(@.code=='publisher')].values[0].dictionaryValue").value("Znak"));
    }

    @Test
    void dictionaryMismatchDropsValueAndActiveIncompleteIsRejected() throws Exception {
        // Sibling leaves: same inherited title, different publisher dictionaries (cannot nest — codes unique in ancestry).
        jdbc.update("DELETE FROM attribute_definition WHERE id = ?", PUBLISHER);
        jdbc.update(
                "INSERT INTO category (id, parent_id, name, path, path_label) VALUES (?, ?, 'A', '/root/a', 'Root / A')",
                CAT_A,
                ROOT);
        jdbc.update(
                "INSERT INTO category (id, parent_id, name, path, path_label) VALUES (?, ?, 'B', '/root/b', 'Root / B')",
                CAT_B,
                ROOT);
        jdbc.update("INSERT INTO dictionary (id, name) VALUES (?, 'Imprints')", OTHER_DICT);
        jdbc.update(
                """
                INSERT INTO attribute_definition (id, owner_category_id, code, name, type, required, multi_value, dictionary_id)
                VALUES (?, ?, 'publisher', 'Publisher', 'DICTIONARY', true, false, ?)
                """,
                PUBLISHER,
                CAT_A,
                PUBLISHERS_DICT);
        jdbc.update(
                """
                INSERT INTO attribute_definition (id, owner_category_id, code, name, type, required, multi_value, dictionary_id)
                VALUES (?, ?, 'publisher', 'Publisher', 'DICTIONARY', true, false, ?)
                """,
                PUBLISHER_B,
                CAT_B,
                OTHER_DICT);

        String created = mvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"ean":"302","name":"Book","categoryId":"%s","status":"ACTIVE","attributes":[
                                  {"attributeDefinitionId":"%s","values":[{"text":"Kasacja"}]},
                                  {"attributeDefinitionId":"%s","values":[{"dictionaryValueId":"%s"}]}
                                ]}
                                """
                                        .formatted(CAT_A, TITLE, PUBLISHER, ZNAK)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(created, "$.id");

        mvc.perform(put("/api/products/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"ean":"302","name":"Book","categoryId":"%s","status":"ACTIVE","version":0,"attributes":[
                                  {"attributeDefinitionId":"%s","values":[{"text":"Kasacja"}]},
                                  {"attributeDefinitionId":"%s","values":[{"dictionaryValueId":"%s"}]}
                                ]}
                                """
                                        .formatted(CAT_B, TITLE, PUBLISHER, ZNAK)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ACTIVE_INCOMPLETE"))
                .andExpect(jsonPath("$.fields[0].name").value("publisher"));
    }
}
