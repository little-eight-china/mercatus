package com.mercatus.order.application.service;

import com.mercatus.order.domain.valueobject.UserId;

public interface CartService {
    void clearCart(UserId userId);
}
