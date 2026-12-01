package com.empik.catalog.product.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record EavRow(
        UUID id,
        UUID productId,
        UUID attributeDefinitionId,
        String valueText,
        BigDecimal valueNumber,
        Boolean valueBoolean,
        UUID dictionaryValueId) {

    public AttributeValue toValue() {
        if (valueText != null) {
            return new AttributeValue.Text(valueText);
        }
        if (valueNumber != null) {
            return new AttributeValue.Number(valueNumber);
        }
        if (valueBoolean != null) {
            return new AttributeValue.Bool(valueBoolean);
        }
        if (dictionaryValueId != null) {
            return new AttributeValue.Dictionary(dictionaryValueId);
        }
        throw new IllegalStateException("EAV row " + id + " has no value column set");
    }

    public static EavRow of(UUID productId, UUID attributeDefinitionId, AttributeValue value) {
        UUID id = UUID.randomUUID();
        return switch (value) {
            case AttributeValue.Text t -> new EavRow(id, productId, attributeDefinitionId, t.value(), null, null, null);
            case AttributeValue.Number n -> new EavRow(id, productId, attributeDefinitionId, null, n.value(), null, null);
            case AttributeValue.Bool b -> new EavRow(id, productId, attributeDefinitionId, null, null, b.value(), null);
            case AttributeValue.Dictionary d ->
                    new EavRow(id, productId, attributeDefinitionId, null, null, null, d.dictionaryValueId());
        };
    }
}
