package com.empik.catalog.dictionary.application;

import com.empik.catalog.dictionary.domain.DictionaryValue;
import com.empik.catalog.dictionary.infrastructure.DictionaryRepository;

import com.empik.catalog.shared.ApiException;

import com.empik.catalog.shared.Page;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class DictionaryService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final DictionaryRepository dictionaries;

    public DictionaryService(DictionaryRepository dictionaries) {
        this.dictionaries = dictionaries;
    }

    public Page<DictionaryValue> search(UUID dictionaryId, String q, Integer page, Integer size) {
        requireDictionary(dictionaryId);
        int safePage = Math.max(page == null ? 0 : page, 0);
        int safeSize = Math.min(Math.max(size == null ? DEFAULT_SIZE : size, 1), MAX_SIZE);
        String query = q == null ? "" : q.trim();
        List<DictionaryValue> content = dictionaries.search(dictionaryId, query, safePage * safeSize, safeSize);
        return new Page<>(content, safePage, safeSize, dictionaries.count(dictionaryId, query));
    }

    public DictionaryValue create(UUID dictionaryId, String rawValue) {
        requireDictionary(dictionaryId);
        String value = rawValue == null ? "" : rawValue.trim();
        if (value.isEmpty()) {
            throw ApiException.validation("Value must not be blank", "value", "REQUIRED", "Value must not be blank");
        }
        if (dictionaries.valueExistsIgnoreCase(dictionaryId, value)) {
            throw ApiException.conflict("Dictionary value already exists");
        }
        UUID id = UUID.randomUUID();
        try {
            dictionaries.insertValue(id, dictionaryId, value);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("Dictionary value already exists");
        }
        return new DictionaryValue(id, dictionaryId, value);
    }

    private void requireDictionary(UUID dictionaryId) {
        if (!dictionaries.exists(dictionaryId)) {
            throw ApiException.notFound("Dictionary not found: " + dictionaryId);
        }
    }
}
