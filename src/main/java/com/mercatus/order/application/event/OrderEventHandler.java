package com.mercatus.order.application.event;

import com.mercatus.order.application.service.CartService;
import com.mercatus.order.application.service.StockService;
import com.mercatus.order.domain.event.OrderCancelledEvent;
import com.mercatus.order.domain.event.OrderCreatedEvent;

public class OrderEventHandler {

    private final StockService stockService;
    private final CartService cartService;

    public OrderEventHandler(StockService stockService, CartService cartService) {
        this.stockService = stockService;
        this.cartService = cartService;
    }

    public void onOrderCreated(OrderCreatedEvent event) {
        cartService.clearCart(event.userId());
    }

    public void onOrderCancelled(OrderCancelledEvent event) {
        for (var item : event.items()) {
            stockService.releaseStock(item.productId(), item.quantity());
        }
    }
}
