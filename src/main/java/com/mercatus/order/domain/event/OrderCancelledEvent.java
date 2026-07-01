package com.mercatus.order.domain.event;

import com.mercatus.order.domain.entity.OrderItem;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;
import java.util.List;

public record OrderCancelledEvent(
    OrderId orderId,
    UserId userId,
    List<OrderItem> items,
    Instant occurredAt
) implements DomainEvent {

    public OrderCancelledEvent(OrderId orderId, UserId userId, List<OrderItem> items) {
        this(orderId, userId, items, Instant.now());
    }
}
