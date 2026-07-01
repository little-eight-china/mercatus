package com.mercatus.order.infrastructure.messaging;

import com.mercatus.order.domain.event.DomainEvent;

import java.util.List;

public interface DomainEventPublisher {
    void publishAll(List<DomainEvent> events);
}
