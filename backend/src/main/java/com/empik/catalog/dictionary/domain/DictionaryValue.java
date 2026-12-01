package com.empik.catalog.dictionary.domain;

import java.util.UUID;

public record DictionaryValue(UUID id, UUID dictionaryId, String value) {
}
