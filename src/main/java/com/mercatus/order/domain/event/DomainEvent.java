package com.mercatus.order.domain.event;

import java.time.Instant;

public interface DomainEvent {
    Instant occurredAt();
}
