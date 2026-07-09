package com.mercatus.order.application.port;

import com.mercatus.order.domain.event.DomainEvent;

import java.util.List;

public interface DomainEventPublisher {

    void publishAll(List<DomainEvent> events);
}
