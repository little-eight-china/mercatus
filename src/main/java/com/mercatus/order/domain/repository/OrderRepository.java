package com.mercatus.order.domain.repository;

import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.util.List;
import java.util.Optional;

public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(OrderId orderId);

    List<Order> findByUserId(UserId userId);
}
