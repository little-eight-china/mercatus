package com.mercatus.order.application.dto;

import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.entity.OrderItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderRepresentation(
    String orderId,
    String userId,
    String status,
    String statusLabel,
    String province,
    String city,
    String district,
    String detail,
    String postalCode,
    BigDecimal totalAmount,
    Instant createdAt,
    Instant paidAt,
    Instant shippedAt,
    List<OrderItemRepresentation> items
) {
    public static OrderRepresentation from(Order order) {
        List<OrderItemRepresentation> itemReps = order.items().stream()
            .map(OrderRepresentation::fromItem)
            .toList();

        return new OrderRepresentation(
            order.orderId().value(),
            order.userId().value(),
            order.status().name(),
            order.status().label(),
            order.shippingAddress().province(),
            order.shippingAddress().city(),
            order.shippingAddress().district(),
            order.shippingAddress().detail(),
            order.shippingAddress().postalCode(),
            order.totalAmount().amount(),
            order.createdAt(),
            order.paidAt(),
            order.shippedAt(),
            itemReps
        );
    }

    private static OrderItemRepresentation fromItem(OrderItem item) {
        return new OrderItemRepresentation(
            item.orderItemId().value(),
            item.productId().value(),
            item.productName(),
            item.unitPrice().amount(),
            item.quantity(),
            item.subtotal().amount()
        );
    }
}
