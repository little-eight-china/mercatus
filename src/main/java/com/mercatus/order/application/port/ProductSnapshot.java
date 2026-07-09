package com.mercatus.order.application.port;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.ProductId;

public record ProductSnapshot(
    ProductId productId,
    String name,
    Money unitPrice,
    int availableStock
) {}
