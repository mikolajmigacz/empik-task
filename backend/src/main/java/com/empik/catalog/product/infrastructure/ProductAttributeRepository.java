package com.empik.catalog.product.infrastructure;

import com.empik.catalog.product.domain.EavRow;
import java.sql.Types;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProductAttributeRepository {

    private static final String EAV_INSERT = "INSERT INTO product_attribute_value"
            + " (id, product_id, attribute_definition_id, value_text, value_number, value_boolean, dictionary_value_id)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)";

    private final JdbcClient jdbc;
    private final JdbcTemplate jdbcTemplate;

    public ProductAttributeRepository(JdbcClient jdbc, JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbc;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<EavRow> findRows(UUID productId) {
        return jdbc.sql("""
                        SELECT id, product_id, attribute_definition_id,
                               value_text, value_number, value_boolean, dictionary_value_id
                        FROM product_attribute_value WHERE product_id = :productId
                        """)
                .param("productId", productId)
                .query((rs, n) -> new EavRow(
                        rs.getObject("id", UUID.class),
                        rs.getObject("product_id", UUID.class),
                        rs.getObject("attribute_definition_id", UUID.class),
                        rs.getString("value_text"),
                        rs.getBigDecimal("value_number"),
                        rs.getObject("value_boolean", Boolean.class),
                        rs.getObject("dictionary_value_id", UUID.class)))
                .list();
    }

    public void deleteRows(UUID productId) {
        jdbc.sql("DELETE FROM product_attribute_value WHERE product_id = :productId")
                .param("productId", productId)
                .update();
    }

    public void deleteRows(UUID productId, UUID attributeDefinitionId) {
        jdbc.sql("DELETE FROM product_attribute_value"
                        + " WHERE product_id = :productId AND attribute_definition_id = :defId")
                .param("productId", productId)
                .param("defId", attributeDefinitionId)
                .update();
    }

    public void insertRows(List<EavRow> rows) {
        if (rows.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate(EAV_INSERT, rows, 1000, (ps, r) -> {
            ps.setObject(1, r.id());
            ps.setObject(2, r.productId());
            ps.setObject(3, r.attributeDefinitionId());
            ps.setString(4, r.valueText());
            ps.setBigDecimal(5, r.valueNumber());
            ps.setObject(6, r.valueBoolean(), Types.BOOLEAN);
            ps.setObject(7, r.dictionaryValueId());
        });
    }
}
