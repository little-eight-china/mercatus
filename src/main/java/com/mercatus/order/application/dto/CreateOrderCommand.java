package com.mercatus.order.application.dto;

import java.util.List;

public record CreateOrderCommand(
    String userId,
    String province,
    String city,
    String district,
    String detail,
    String postalCode,
    List<ItemInput> items
) {
    public record ItemInput(
        String productId,
        String productName,
        double unitPrice,
        int quantity
    ) {}
}
