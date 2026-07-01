package com.mercatus.order.domain.event;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;

public record OrderPaidEvent(
    OrderId orderId,
    UserId userId,
    Money totalAmount,
    Instant occurredAt
) implements DomainEvent {

    public OrderPaidEvent(OrderId orderId, UserId userId, Money totalAmount) {
        this(orderId, userId, totalAmount, Instant.now());
    }
}
