package com.empik.catalog.category.infrastructure;

import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.category.domain.AttributeType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AttributeRepository {

    private static final String SELECT =
            "SELECT id, owner_category_id, code, name, type, required, multi_value, dictionary_id"
                    + " FROM attribute_definition";

    private final JdbcClient jdbc;

    public AttributeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<AttributeDefinition> findById(UUID id) {
        return jdbc.sql(SELECT + " WHERE id = :id")
                .param("id", id)
                .query(AttributeRepository::map)
                .optional();
    }

    public List<AttributeDefinition> findByIds(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(SELECT + " WHERE id IN (:ids)")
                .param("ids", List.copyOf(ids))
                .query(AttributeRepository::map)
                .list();
    }

    public List<AttributeDefinition> findByOwnerCategoryIds(Collection<UUID> ownerIds) {
        if (ownerIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(SELECT + " WHERE owner_category_id IN (:ids)")
                .param("ids", List.copyOf(ownerIds))
                .query(AttributeRepository::map)
                .list();
    }

    private static AttributeDefinition map(ResultSet rs, int row) throws SQLException {
        return new AttributeDefinition(
                rs.getObject("id", UUID.class),
                rs.getObject("owner_category_id", UUID.class),
                rs.getString("code"),
                rs.getString("name"),
                AttributeType.valueOf(rs.getString("type")),
                rs.getBoolean("required"),
                rs.getBoolean("multi_value"),
                rs.getObject("dictionary_id", UUID.class));
    }
}
