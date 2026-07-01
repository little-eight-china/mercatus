package com.mercatus.order.domain.aggregate;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.ProductId;

public record OrderItemInput(
    ProductId productId,
    String productName,
    Money unitPrice,
    int quantity
) {}
