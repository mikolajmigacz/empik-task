package com.empik.catalog.product.api.dto;

import com.empik.catalog.product.domain.AttributeValue;
import com.empik.catalog.product.domain.EavRow;
import com.empik.catalog.shared.ApiException;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

public record ScalarValueDto(
        String text,
        BigDecimal number,
        @JsonProperty("boolean") Boolean bool,
        UUID dictionaryValueId,
        String dictionaryValue) {

    AttributeValue toValue() {
        long present = Stream.of(text, number, bool, dictionaryValueId).filter(v -> v != null).count();
        if (present != 1) {
            throw ApiException.validation(
                    "Each value must set exactly one scalar field",
                    "values",
                    "VALIDATION",
                    "Expected exactly one of text/number/boolean/dictionaryValueId");
        }
        if (text != null) {
            return new AttributeValue.Text(text);
        }
        if (number != null) {
            return new AttributeValue.Number(number);
        }
        if (bool != null) {
            return new AttributeValue.Bool(bool);
        }
        return new AttributeValue.Dictionary(dictionaryValueId);
    }

    public static ScalarValueDto from(EavRow r, Map<UUID, String> labels) {
        if (r.valueText() != null) {
            return new ScalarValueDto(r.valueText(), null, null, null, null);
        }
        if (r.valueNumber() != null) {
            return new ScalarValueDto(null, r.valueNumber(), null, null, null);
        }
        if (r.valueBoolean() != null) {
            return new ScalarValueDto(null, null, r.valueBoolean(), null, null);
        }
        return new ScalarValueDto(null, null, null, r.dictionaryValueId(), labels.get(r.dictionaryValueId()));
    }
}
