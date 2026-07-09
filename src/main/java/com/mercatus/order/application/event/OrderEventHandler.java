package com.mercatus.order.application.event;

import com.mercatus.order.application.port.CartService;
import com.mercatus.order.application.port.ProductCatalog;
import com.mercatus.order.domain.event.OrderCancelledEvent;
import com.mercatus.order.domain.event.OrderCreatedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderEventHandler {

    private final ProductCatalog productCatalog;
    private final CartService cartService;

    public OrderEventHandler(ProductCatalog productCatalog, CartService cartService) {
        this.productCatalog = productCatalog;
        this.cartService = cartService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCreated(OrderCreatedEvent event) {
        cartService.clearCart(event.userId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCancelled(OrderCancelledEvent event) {
        for (var item : event.items()) {
            productCatalog.releaseStock(item.productId(), item.quantity());
        }
    }
}
