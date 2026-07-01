package com.mercatus.order.domain.service;

import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.aggregate.OrderItemInput;
import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.UserId;

import java.util.List;

public interface OrderDomainService {

    Order createOrder(UserId userId, Address address, List<OrderItemInput> itemInputs);
}
