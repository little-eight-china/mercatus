package com.mercatus.order.domain.event;

import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;

public record OrderShippedEvent(
    OrderId orderId,
    UserId userId,
    Address shippingAddress,
    Instant occurredAt
) implements DomainEvent {

    public OrderShippedEvent(OrderId orderId, UserId userId, Address shippingAddress) {
        this(orderId, userId, shippingAddress, Instant.now());
    }
}
