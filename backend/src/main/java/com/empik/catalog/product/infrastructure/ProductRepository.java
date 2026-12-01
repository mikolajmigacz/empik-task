package com.empik.catalog.product.infrastructure;

import com.empik.catalog.product.domain.Product;
import com.empik.catalog.product.domain.ProductFilter;
import com.empik.catalog.product.domain.ProductStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProductRepository {

    private static final String COLUMNS = "p.id, p.ean, p.name, p.category_id, p.status, p.updated_at, p.version,"
            + " p.category_path_label, p.completeness_filled, p.completeness_total";

    private final JdbcClient jdbc;
    private final JdbcTemplate jdbcTemplate;

    public ProductRepository(JdbcClient jdbc, JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbc;
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Product> findById(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM product p WHERE p.id = :id")
                .param("id", id)
                .query(ProductRepository::map)
                .optional();
    }

    public boolean eanTaken(String ean, UUID excludeId) {
        if (excludeId == null) {
            return jdbc.sql("SELECT EXISTS(SELECT 1 FROM product WHERE ean = :ean)")
                    .param("ean", ean)
                    .query(Boolean.class)
                    .single();
        }
        return jdbc.sql("SELECT EXISTS(SELECT 1 FROM product WHERE ean = :ean AND id <> :excludeId)")
                .param("ean", ean)
                .param("excludeId", excludeId)
                .query(Boolean.class)
                .single();
    }

    public void insert(Product p) {
        jdbc.sql("""
                        INSERT INTO product
                          (id, ean, name, category_id, status, updated_at, version,
                           category_path_label, completeness_filled, completeness_total)
                        VALUES
                          (:id, :ean, :name, :categoryId, :status, :updatedAt, :version,
                           :pathLabel, :filled, :total)
                        """)
                .params(productParams(p))
                .update();
    }

    public void insertAll(List<Product> batch) {
        jdbcTemplate.batchUpdate("""
                INSERT INTO product
                  (id, ean, name, category_id, status, updated_at, version,
                   category_path_label, completeness_filled, completeness_total)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, batch, 1000, (ps, p) -> {
            ps.setObject(1, p.id());
            ps.setString(2, p.ean());
            ps.setString(3, p.name());
            ps.setObject(4, p.categoryId());
            ps.setString(5, p.status().name());
            ps.setTimestamp(6, Timestamp.from(p.updatedAt()));
            ps.setInt(7, p.version());
            ps.setString(8, p.categoryPathLabel());
            ps.setInt(9, p.completenessFilled());
            ps.setInt(10, p.completenessTotal());
        });
    }

    /** Compare-and-set on version; returns rows updated (0 = lost the race). */
    public int update(Product p, int expectedVersion) {
        Map<String, Object> params = productParams(p);
        params.put("expectedVersion", expectedVersion);
        return jdbc.sql("""
                        UPDATE product
                        SET ean = :ean, name = :name, category_id = :categoryId, status = :status,
                            updated_at = :updatedAt, version = :version, category_path_label = :pathLabel,
                            completeness_filled = :filled, completeness_total = :total
                        WHERE id = :id AND version = :expectedVersion
                        """)
                .params(params)
                .update();
    }

    public List<Product> search(ProductFilter f, String pathPrefix) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM product p");
        appendFromWhere(sql, f, pathPrefix);
        sql.append(" ORDER BY ");
        if (f.q() != null) {
            sql.append("CASE WHEN p.ean = :q THEN 0 ELSE 1 END, ");
        }
        sql.append(f.sortByName() ? "p.name" : "p.updated_at").append(f.ascending() ? " ASC" : " DESC");
        sql.append(", p.id LIMIT :limit OFFSET :offset");
        Map<String, Object> params = filterParams(f, pathPrefix);
        params.put("limit", f.size());
        params.put("offset", f.page() * f.size());
        return jdbc.sql(sql.toString()).params(params).query(ProductRepository::map).list();
    }

    public long count(ProductFilter f, String pathPrefix) {
        StringBuilder sql = new StringBuilder("SELECT count(*) FROM product p");
        appendFromWhere(sql, f, pathPrefix);
        return jdbc.sql(sql.toString()).params(filterParams(f, pathPrefix)).query(Long.class).single();
    }

    /** All matching ids without paging — used to freeze bulk membership. */
    public List<UUID> findIds(ProductFilter f, String pathPrefix) {
        StringBuilder sql = new StringBuilder("SELECT p.id FROM product p");
        appendFromWhere(sql, f, pathPrefix);
        return jdbc.sql(sql.toString())
                .params(filterParams(f, pathPrefix))
                .query((rs, n) -> rs.getObject("id", UUID.class))
                .list();
    }

    private static Map<String, Object> productParams(Product p) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", p.id());
        m.put("ean", p.ean());
        m.put("name", p.name());
        m.put("categoryId", p.categoryId());
        m.put("status", p.status().name());
        m.put("updatedAt", Timestamp.from(p.updatedAt()));
        m.put("version", p.version());
        m.put("pathLabel", p.categoryPathLabel());
        m.put("filled", p.completenessFilled());
        m.put("total", p.completenessTotal());
        return m;
    }

    private static void appendFromWhere(StringBuilder sql, ProductFilter f, String pathPrefix) {
        if (pathPrefix != null) {
            // subtree = the category itself or anything below it (prefix match on materialized path)
            sql.append(" JOIN category c ON c.id = p.category_id"
                    + " AND (c.path = :pathPrefix OR c.path LIKE :pathPrefix || '/%')");
        }
        sql.append(" WHERE 1=1");
        if (f.q() != null) {
            sql.append(" AND (p.ean = :q OR p.name ILIKE '%' || :q || '%')");
        }
        if (f.status() != null) {
            sql.append(" AND p.status = :status");
        }
        if (f.attrId() != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM product_attribute_value pav WHERE pav.product_id = p.id"
                    + " AND pav.attribute_definition_id = :attrId AND pav.dictionary_value_id = :dictValueId)");
        }
    }

    private static Map<String, Object> filterParams(ProductFilter f, String pathPrefix) {
        Map<String, Object> params = new HashMap<>();
        if (pathPrefix != null) {
            params.put("pathPrefix", pathPrefix);
        }
        if (f.q() != null) {
            params.put("q", f.q());
        }
        if (f.status() != null) {
            params.put("status", f.status().name());
        }
        if (f.attrId() != null) {
            params.put("attrId", f.attrId());
            params.put("dictValueId", f.dictValueId());
        }
        return params;
    }

    private static Product map(ResultSet rs, int row) throws SQLException {
        return new Product(
                rs.getObject("id", UUID.class),
                rs.getString("ean"),
                rs.getString("name"),
                rs.getObject("category_id", UUID.class),
                ProductStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("updated_at").toInstant(),
                rs.getInt("version"),
                rs.getString("category_path_label"),
                rs.getInt("completeness_filled"),
                rs.getInt("completeness_total"));
    }
}
