package com.empik.catalog.dictionary.api.dto;

import com.empik.catalog.dictionary.domain.DictionaryValue;
import java.util.UUID;

public record DictionaryValueResponse(UUID id, String value) {
    public static DictionaryValueResponse from(DictionaryValue v) {
        return new DictionaryValueResponse(v.id(), v.value());
    }
}
