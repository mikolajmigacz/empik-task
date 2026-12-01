package com.empik.catalog.product.domain;

import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.category.domain.AttributeType;
import com.empik.catalog.dictionary.domain.DictionaryValue;
import com.empik.catalog.shared.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AttributeValueValidator {

    private AttributeValueValidator() {
    }

    public static void validate(AttributeDefinition def, List<AttributeValue> values, Map<UUID, DictionaryValue> dictById) {
        if (!def.multiValue() && values.size() > 1) {
            throw ApiException.validation(
                    "Attribute " + def.code() + " does not allow multiple values",
                    def.code(),
                    "MULTI_VALUE_NOT_ALLOWED",
                    "Attribute does not allow multiple values");
        }
        for (AttributeValue v : values) {
            boolean matches = switch (def.type()) {
                case TEXT -> v instanceof AttributeValue.Text;
                case NUMBER -> v instanceof AttributeValue.Number;
                case BOOLEAN -> v instanceof AttributeValue.Bool;
                case DICTIONARY -> v instanceof AttributeValue.Dictionary;
            };
            if (!matches) {
                throw ApiException.validation(
                        "Value type does not match attribute " + def.code(),
                        def.code(),
                        "TYPE_MISMATCH",
                        "Value type does not match definition");
            }
        }
        if (def.type() != AttributeType.DICTIONARY) {
            return;
        }
        if (def.dictionaryId() == null) {
            throw ApiException.validation(
                    "DICTIONARY attribute " + def.code() + " has no dictionaryId",
                    def.code(),
                    "VALIDATION",
                    "Missing dictionaryId on definition");
        }
        for (AttributeValue v : values) {
            UUID id = ((AttributeValue.Dictionary) v).dictionaryValueId();
            DictionaryValue dv = dictById.get(id);
            if (dv == null) {
                throw ApiException.validation(
                        "Dictionary value not found: " + id, def.code(), "VALIDATION", "Unknown dictionaryValueId");
            }
            if (!dv.dictionaryId().equals(def.dictionaryId())) {
                throw ApiException.validation(
                        "Dictionary value " + id + " does not belong to dictionary " + def.dictionaryId(),
                        def.code(),
                        "DICTIONARY_MISMATCH",
                        "Wrong dictionary");
            }
        }
    }
}
