package com.mercatus.order.domain.valueobject;

import java.util.Objects;

public record UserId(String value) {

    public UserId {
        Objects.requireNonNull(value, "userId must not be null");
    }

    public static UserId of(String value) {
        return new UserId(value);
    }
}
