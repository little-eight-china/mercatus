package com.mercatus.order.infrastructure.service;

import com.mercatus.order.application.port.CartService;
import com.mercatus.order.domain.valueobject.UserId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class CartServiceStub implements CartService {

    private static final Logger log = LoggerFactory.getLogger(CartServiceStub.class);

    @Override
    public void clearCart(UserId userId) {
        log.info("Cart cleared for user {} (stub — replace with CartContext)", userId.value());
    }
}
