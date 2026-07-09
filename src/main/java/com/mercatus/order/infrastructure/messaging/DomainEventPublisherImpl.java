package com.mercatus.order.infrastructure.messaging;

import com.mercatus.order.application.port.DomainEventPublisher;
import com.mercatus.order.domain.event.DomainEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DomainEventPublisherImpl implements DomainEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public DomainEventPublisherImpl(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Override
    public void publishAll(List<DomainEvent> events) {
        events.forEach(applicationEventPublisher::publishEvent);
    }
}
