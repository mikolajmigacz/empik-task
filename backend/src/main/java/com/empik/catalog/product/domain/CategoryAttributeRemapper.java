package com.empik.catalog.product.domain;

import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.category.domain.AttributeType;
import com.empik.catalog.shared.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.stereotype.Component;

/**
 * Keep-by-code remap when product category changes.
 * Drops orphan codes, type mismatches and dictionary mismatches.
 */
@Component
public class CategoryAttributeRemapper {

    public List<Assignment> remap(
            List<Assignment> incoming,
            List<AttributeDefinition> oldEffective,
            List<AttributeDefinition> newEffective,
            Function<UUID, AttributeDefinition> fallbackLookup) {
        Map<UUID, AttributeDefinition> oldById = oldEffective.stream()
                .collect(java.util.stream.Collectors.toMap(AttributeDefinition::id, Function.identity()));
        Map<String, AttributeDefinition> newByCode = newEffective.stream()
                .collect(java.util.stream.Collectors.toMap(AttributeDefinition::code, Function.identity()));

        List<Assignment> out = new ArrayList<>(incoming.size());
        for (Assignment a : incoming) {
            AttributeDefinition def = oldById.get(a.attributeDefinitionId());
            if (def == null) {
                def = fallbackLookup.apply(a.attributeDefinitionId());
                if (def == null) {
                    throw ApiException.validation(
                            "Unknown attributeDefinitionId: " + a.attributeDefinitionId(),
                            "attributes",
                            "VALIDATION",
                            "Unknown attributeDefinitionId: " + a.attributeDefinitionId());
                }
            }
            AttributeDefinition target = newByCode.get(def.code());
            if (target == null || target.type() != def.type()) {
                continue;
            }
            if (target.type() == AttributeType.DICTIONARY && !target.dictionaryId().equals(def.dictionaryId())) {
                continue;
            }
            out.add(new Assignment(target.id(), a.values()));
        }
        return out;
    }
}
