package com.mercatus.order.application.dto;

import java.util.List;

/**
 * Create-order command. Price and product name are resolved from ProductCatalog —
 * clients only supply productId + quantity.
 */
public record CreateOrderCommand(
    String userId,
    String province,
    String city,
    String district,
    String detail,
    String postalCode,
    List<ItemInput> items
) {
    public CreateOrderCommand {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId must not be blank");
        }
        if (province == null || province.isBlank()) {
            throw new IllegalArgumentException("province must not be blank");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("city must not be blank");
        }
        if (detail == null || detail.isBlank()) {
            throw new IllegalArgumentException("detail must not be blank");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("items must not be empty");
        }
    }

    public record ItemInput(String productId, int quantity) {
        public ItemInput {
            if (productId == null || productId.isBlank()) {
                throw new IllegalArgumentException("productId must not be blank");
            }
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be positive");
            }
        }
    }
}
