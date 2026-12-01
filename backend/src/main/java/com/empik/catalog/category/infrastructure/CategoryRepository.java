package com.empik.catalog.category.infrastructure;

import com.empik.catalog.category.domain.Category;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CategoryRepository {

    private static final String COLUMNS = "id, parent_id, name, path, path_label";

    private final JdbcClient jdbc;

    public CategoryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Category> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM category ORDER BY path")
                .query(CategoryRepository::map)
                .list();
    }

    public Optional<Category> findById(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM category WHERE id = :id")
                .param("id", id)
                .query(CategoryRepository::map)
                .optional();
    }

    public List<Category> findChainFromRoot(UUID id) {
        return jdbc.sql("""
                        WITH RECURSIVE chain AS (
                          SELECT id, parent_id, name, path, path_label, 0 AS depth
                          FROM category WHERE id = :id
                          UNION ALL
                          SELECT c.id, c.parent_id, c.name, c.path, c.path_label, chain.depth + 1
                          FROM category c JOIN chain ON c.id = chain.parent_id
                          WHERE chain.depth < 64
                        )
                        SELECT %s FROM chain ORDER BY depth DESC
                        """.formatted(COLUMNS))
                .param("id", id)
                .query(CategoryRepository::map)
                .list();
    }

    private static Category map(ResultSet rs, int row) throws SQLException {
        return new Category(
                rs.getObject("id", UUID.class),
                rs.getObject("parent_id", UUID.class),
                rs.getString("name"),
                rs.getString("path"),
                rs.getString("path_label"));
    }
}
