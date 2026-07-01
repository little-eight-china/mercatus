package com.mercatus.order.infrastructure.service;

import com.mercatus.order.application.service.StockService;
import com.mercatus.order.domain.valueobject.ProductId;
import org.springframework.stereotype.Service;

@Service
public class StockServiceStub implements StockService {

    @Override
    public boolean deductStock(ProductId productId, int quantity) {
        // MVP stub: 始终返回 true，后续接入 ProductContext
        return true;
    }

    @Override
    public void releaseStock(ProductId productId, int quantity) {
        // MVP stub: 空实现，后续接入 ProductContext
    }
}
