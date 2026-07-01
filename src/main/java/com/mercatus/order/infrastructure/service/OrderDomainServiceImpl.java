package com.mercatus.order.infrastructure.service;

import com.mercatus.order.application.service.StockService;
import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.aggregate.OrderItemInput;
import com.mercatus.order.domain.service.InsufficientStockException;
import com.mercatus.order.domain.service.OrderDomainService;
import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.UserId;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderDomainServiceImpl implements OrderDomainService {

    private final StockService stockService;

    public OrderDomainServiceImpl(StockService stockService) {
        this.stockService = stockService;
    }

    @Override
    public Order createOrder(UserId userId, Address address, List<OrderItemInput> itemInputs) {
        // 1. 校验并扣减库存（强一致）
        for (OrderItemInput input : itemInputs) {
            boolean success = stockService.deductStock(input.productId(), input.quantity());
            if (!success) {
                throw new InsufficientStockException(input.productId().value());
            }
        }

        // 2. 创建 Order 聚合根
        return Order.create(userId, address, itemInputs);
    }
}
