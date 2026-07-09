package com.mercatus.order.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record OrderItemId(String value) {

    public OrderItemId {
        Objects.requireNonNull(value, "orderItemId must not be null");
    }

    public static OrderItemId generate() {
        return new OrderItemId(UUID.randomUUID().toString());
    }

    public static OrderItemId of(String value) {
        return new OrderItemId(value);
    }
}
