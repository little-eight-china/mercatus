package com.mercatus.order.domain.event;

import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;

public record OrderDeliveredEvent(
    OrderId orderId,
    UserId userId,
    Instant occurredAt
) implements DomainEvent {

    public OrderDeliveredEvent(OrderId orderId, UserId userId) {
        this(orderId, userId, Instant.now());
    }
}
