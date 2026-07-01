package com.mercatus.order.infrastructure.config;

import com.mercatus.order.application.event.OrderEventHandler;
import com.mercatus.order.application.service.CartService;
import com.mercatus.order.application.service.StockService;
import com.mercatus.order.domain.event.OrderCancelledEvent;
import com.mercatus.order.domain.event.OrderCreatedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class SpringOrderEventListener {

    private final OrderEventHandler handler;

    public SpringOrderEventListener(OrderEventHandler handler) {
        this.handler = handler;
    }

    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        handler.onOrderCreated(event);
    }

    @EventListener
    public void onOrderCancelled(OrderCancelledEvent event) {
        handler.onOrderCancelled(event);
    }
}
