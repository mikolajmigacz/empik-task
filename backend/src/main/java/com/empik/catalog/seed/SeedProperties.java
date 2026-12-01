package com.empik.catalog.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "catalog.seed")
public record SeedProperties(
        @DefaultValue("full") String mode,
        @DefaultValue("200000") int products,
        @DefaultValue("500") int categories,
        @DefaultValue("300") int attributes,
        @DefaultValue("50000") int dictionaryValues,
        @DefaultValue("0.30") double activeRatio,
        @DefaultValue("20") int avgValuesPerProduct,
        @DefaultValue("true") boolean wipe) {

    public boolean isDemo() {
        return "demo".equalsIgnoreCase(mode);
    }

    public SeedProperties effective() {
        if (!isDemo()) {
            return this;
        }
        return new SeedProperties(mode, 120, 48, 24, 220, activeRatio, 10, wipe);
    }
}
