package com.empik.catalog;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

/** Shared Postgres container + clean fixture: root category "Root" with a required TEXT "title" and a DICTIONARY "publisher". */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class PostgresIT {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("catalog")
            .withUsername("catalog")
            .withPassword("catalog");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("catalog.bulk.worker-interval-ms", () -> "200");
    }

    protected static final UUID ROOT = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    protected static final UUID TITLE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    protected static final UUID PUBLISHER = UUID.fromString("22222222-2222-2222-2222-222222222222");
    protected static final UUID PUBLISHERS_DICT = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    protected static final UUID ZNAK = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void resetFixture() {
        for (String table : new String[] {"bulk_job_item", "bulk_job", "product_attribute_value", "product",
                "attribute_definition", "dictionary_value", "dictionary", "category"}) {
            jdbc.update("DELETE FROM " + table);
        }
        jdbc.update("INSERT INTO category (id, parent_id, name, path, path_label) VALUES (?, NULL, 'Root', '/root', 'Root')", ROOT);
        jdbc.update("INSERT INTO dictionary (id, name) VALUES (?, 'Publishers')", PUBLISHERS_DICT);
        jdbc.update("INSERT INTO dictionary_value (id, dictionary_id, value) VALUES (?, ?, 'Znak')", ZNAK, PUBLISHERS_DICT);
        jdbc.update("""
                INSERT INTO attribute_definition (id, owner_category_id, code, name, type, required, multi_value, dictionary_id)
                VALUES (?, ?, 'title', 'Title', 'TEXT', true, false, NULL)
                """, TITLE, ROOT);
        jdbc.update("""
                INSERT INTO attribute_definition (id, owner_category_id, code, name, type, required, multi_value, dictionary_id)
                VALUES (?, ?, 'publisher', 'Publisher', 'DICTIONARY', true, false, ?)
                """, PUBLISHER, ROOT, PUBLISHERS_DICT);
    }
}
