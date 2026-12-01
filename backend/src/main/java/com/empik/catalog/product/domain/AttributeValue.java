package com.empik.catalog.product.domain;

import java.math.BigDecimal;
import java.util.UUID;

public sealed interface AttributeValue {
    record Text(String value) implements AttributeValue {
    }

    record Number(BigDecimal value) implements AttributeValue {
    }

    record Bool(boolean value) implements AttributeValue {
    }

    record Dictionary(UUID dictionaryValueId) implements AttributeValue {
    }
}
