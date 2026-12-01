package com.empik.catalog.dictionary.infrastructure;

import com.empik.catalog.dictionary.domain.DictionaryValue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DictionaryRepository {

    private static final String PREFIX_FILTER =
            "dictionary_id = :dictionaryId AND (:q = '' OR lower(value) LIKE lower(:q) || '%')";

    private final JdbcClient jdbc;

    public DictionaryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean exists(UUID dictionaryId) {
        return jdbc.sql("SELECT EXISTS(SELECT 1 FROM dictionary WHERE id = :id)")
                .param("id", dictionaryId)
                .query(Boolean.class)
                .single();
    }

    public List<DictionaryValue> search(UUID dictionaryId, String q, int offset, int limit) {
        return jdbc.sql("SELECT id, dictionary_id, value FROM dictionary_value WHERE " + PREFIX_FILTER
                        + " ORDER BY value LIMIT :limit OFFSET :offset")
                .param("dictionaryId", dictionaryId)
                .param("q", q)
                .param("limit", limit)
                .param("offset", offset)
                .query(DictionaryRepository::map)
                .list();
    }

    public long count(UUID dictionaryId, String q) {
        return jdbc.sql("SELECT count(*) FROM dictionary_value WHERE " + PREFIX_FILTER)
                .param("dictionaryId", dictionaryId)
                .param("q", q)
                .query(Long.class)
                .single();
    }

    public boolean valueExistsIgnoreCase(UUID dictionaryId, String value) {
        return jdbc.sql("SELECT EXISTS(SELECT 1 FROM dictionary_value"
                        + " WHERE dictionary_id = :dictionaryId AND lower(value) = lower(:value))")
                .param("dictionaryId", dictionaryId)
                .param("value", value)
                .query(Boolean.class)
                .single();
    }

    public void insertValue(UUID id, UUID dictionaryId, String value) {
        jdbc.sql("INSERT INTO dictionary_value (id, dictionary_id, value) VALUES (:id, :dictionaryId, :value)")
                .param("id", id)
                .param("dictionaryId", dictionaryId)
                .param("value", value)
                .update();
    }

    public List<DictionaryValue> findValuesByIds(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT id, dictionary_id, value FROM dictionary_value WHERE id IN (:ids)")
                .param("ids", List.copyOf(ids))
                .query(DictionaryRepository::map)
                .list();
    }

    private static DictionaryValue map(ResultSet rs, int row) throws SQLException {
        return new DictionaryValue(
                rs.getObject("id", UUID.class), rs.getObject("dictionary_id", UUID.class), rs.getString("value"));
    }
}
