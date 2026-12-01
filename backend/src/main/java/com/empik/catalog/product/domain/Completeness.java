package com.empik.catalog.product.domain;

import com.empik.catalog.shared.ApiException;

import com.empik.catalog.category.domain.AttributeDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class Completeness {

    public record Result(int filled, int total, List<String> missingCodes) {
        public boolean isComplete() {
            return filled == total;
        }
    }

    public Result evaluate(
            List<AttributeDefinition> effective,
            Map<UUID, List<AttributeValue>> valuesByDefinitionId,
            Map<UUID, UUID> dictionaryIdByValueId) {
        int filled = 0;
        int total = 0;
        List<String> missing = new ArrayList<>();
        for (AttributeDefinition def : effective) {
            if (!def.required()) {
                continue;
            }
            total++;
            List<AttributeValue> values = valuesByDefinitionId.getOrDefault(def.id(), List.of());
            if (isFilled(def, values, dictionaryIdByValueId)) {
                filled++;
            } else {
                missing.add(def.code());
            }
        }
        return new Result(filled, total, missing);
    }

    public void assertCanBeActive(Result result) {
        if (!result.isComplete()) {
            throw ApiException.activeIncomplete(result.missingCodes());
        }
    }

    private static boolean isFilled(
            AttributeDefinition def, List<AttributeValue> values, Map<UUID, UUID> dictionaryIdByValueId) {
        return switch (def.type()) {
            case TEXT -> values.stream()
                    .anyMatch(v -> v instanceof AttributeValue.Text t && !t.value().isBlank());
            case NUMBER -> values.stream().anyMatch(v -> v instanceof AttributeValue.Number);
            case BOOLEAN -> values.stream().anyMatch(v -> v instanceof AttributeValue.Bool);
            case DICTIONARY -> def.dictionaryId() != null
                    && values.stream()
                            .anyMatch(v -> v instanceof AttributeValue.Dictionary d
                                    && def.dictionaryId().equals(dictionaryIdByValueId.get(d.dictionaryValueId())));
        };
    }
}
