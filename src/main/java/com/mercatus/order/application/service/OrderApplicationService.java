package com.mercatus.order.application.service;

import com.mercatus.order.application.dto.CreateOrderCommand;
import com.mercatus.order.application.dto.OrderRepresentation;
import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.aggregate.OrderItemInput;
import com.mercatus.order.domain.event.DomainEvent;
import com.mercatus.order.domain.repository.OrderRepository;
import com.mercatus.order.domain.service.OrderDomainService;
import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.ProductId;
import com.mercatus.order.domain.valueobject.UserId;
import com.mercatus.order.infrastructure.messaging.DomainEventPublisher;

import java.util.List;

public class OrderApplicationService {

    private final OrderDomainService orderDomainService;
    private final OrderRepository orderRepository;
    private final DomainEventPublisher eventPublisher;

    public OrderApplicationService(OrderDomainService orderDomainService,
                                   OrderRepository orderRepository,
                                   DomainEventPublisher eventPublisher) {
        this.orderDomainService = orderDomainService;
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    public OrderId createOrder(CreateOrderCommand command) {
        UserId userId = UserId.of(command.userId());
        Address address = new Address(
            command.province(), command.city(),
            command.district(), command.detail(), command.postalCode()
        );
        List<OrderItemInput> itemInputs = command.items().stream()
            .map(item -> new OrderItemInput(
                ProductId.of(item.productId()),
                item.productName(),
                Money.ofYuan(item.unitPrice(), "CNY"),
                item.quantity()
            ))
            .toList();

        Order order = orderDomainService.createOrder(userId, address, itemInputs);

        orderRepository.save(order);
        publishEvents(order);

        return order.orderId();
    }

    public void payOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.pay();
        orderRepository.save(order);
        publishEvents(order);
    }

    public void shipOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.ship();
        orderRepository.save(order);
        publishEvents(order);
    }

    public void deliverOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.deliver();
        orderRepository.save(order);
        publishEvents(order);
    }

    public void cancelOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.cancel();
        orderRepository.save(order);
        publishEvents(order);
    }

    public OrderRepresentation getOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        return OrderRepresentation.from(order);
    }

    private Order findOrderOrThrow(String orderId) {
        return orderRepository.findById(OrderId.of(orderId))
            .orElseThrow(() -> new IllegalArgumentException("order not found: " + orderId));
    }

    private void publishEvents(Order order) {
        List<DomainEvent> events = order.domainEvents();
        eventPublisher.publishAll(events);
        order.clearDomainEvents();
    }
}
