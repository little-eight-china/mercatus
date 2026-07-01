package com.mercatus.order.domain.valueobject;

import java.util.Objects;

public record ProductId(String value) {

    public ProductId {
        Objects.requireNonNull(value, "productId must not be null");
    }

    public static ProductId of(String value) {
        return new ProductId(value);
    }
}
