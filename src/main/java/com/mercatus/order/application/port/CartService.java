package com.mercatus.order.application.port;

import com.mercatus.order.domain.valueobject.UserId;

public interface CartService {

    void clearCart(UserId userId);
}
