package com.empik.catalog.dictionary;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.empik.catalog.PostgresIT;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class DictionaryValuesIT extends PostgresIT {

    private String url() {
        return "/api/dictionaries/" + PUBLISHERS_DICT + "/values";
    }

    @Test
    void createTrimsAndRejectsCaseInsensitiveDuplicate() throws Exception {
        mvc.perform(post(url()).contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"  Czarne \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.value").value("Czarne"));
        mvc.perform(post(url()).contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"CZARNE\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post(url()).contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }

    @Test
    void searchIsPrefixBasedAndPaged() throws Exception {
        mvc.perform(post(url()).contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"Znakomity\"}"));
        mvc.perform(get(url()).param("q", "zna"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].value").value("Znak"));
        mvc.perform(get(url()).param("q", "nak")).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void unknownDictionaryIs404() throws Exception {
        mvc.perform(get("/api/dictionaries/" + UUID.randomUUID() + "/values"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
