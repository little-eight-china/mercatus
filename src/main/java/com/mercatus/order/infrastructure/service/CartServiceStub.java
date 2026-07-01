package com.mercatus.order.infrastructure.service;

import com.mercatus.order.application.service.CartService;
import com.mercatus.order.domain.valueobject.UserId;
import org.springframework.stereotype.Service;

@Service
public class CartServiceStub implements CartService {

    @Override
    public void clearCart(UserId userId) {
        // MVP stub: 空实现，后续接入 CartContext
    }
}
