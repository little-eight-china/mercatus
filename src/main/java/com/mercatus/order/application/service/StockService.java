package com.mercatus.order.application.service;

import com.mercatus.order.domain.valueobject.ProductId;

public interface StockService {
    boolean deductStock(ProductId productId, int quantity);
    void releaseStock(ProductId productId, int quantity);
}
