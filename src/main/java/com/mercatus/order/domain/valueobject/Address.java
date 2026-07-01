package com.mercatus.order.domain.valueobject;

import java.util.Objects;

public record Address(
    String province,
    String city,
    String district,
    String detail,
    String postalCode
) {
    public Address {
        Objects.requireNonNull(province, "province must not be null");
        Objects.requireNonNull(city, "city must not be null");
        Objects.requireNonNull(detail, "detail must not be null");
    }

    public String fullAddress() {
        return province + city + (district != null ? district : "") + detail;
    }
}
