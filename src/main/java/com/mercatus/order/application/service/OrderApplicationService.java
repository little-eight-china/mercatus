package com.mercatus.order.application.service;

import com.mercatus.order.application.dto.CreateOrderCommand;
import com.mercatus.order.application.dto.OrderRepresentation;
import com.mercatus.order.application.port.DomainEventPublisher;
import com.mercatus.order.application.port.ProductCatalog;
import com.mercatus.order.application.port.ProductSnapshot;
import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.aggregate.OrderItemInput;
import com.mercatus.order.domain.event.DomainEvent;
import com.mercatus.order.domain.exception.OrderNotFoundException;
import com.mercatus.order.domain.repository.OrderRepository;
import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.ProductId;
import com.mercatus.order.domain.valueobject.UserId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

@Service
public class OrderApplicationService {

    private final OrderRepository orderRepository;
    private final ProductCatalog productCatalog;
    private final DomainEventPublisher eventPublisher;

    public OrderApplicationService(OrderRepository orderRepository,
                                   ProductCatalog productCatalog,
                                   DomainEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.productCatalog = productCatalog;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderId createOrder(CreateOrderCommand command) {
        UserId userId = UserId.of(command.userId());
        Address address = new Address(
            command.province(), command.city(),
            command.district(), command.detail(), command.postalCode()
        );

        List<OrderItemInput> itemInputs = new ArrayList<>();
        for (CreateOrderCommand.ItemInput item : command.items()) {
            ProductId productId = ProductId.of(item.productId());
            ProductSnapshot product = productCatalog.requireProduct(productId);
            deductStockWithRollbackCompensation(productId, item.quantity());
            itemInputs.add(new OrderItemInput(
                product.productId(),
                product.name(),
                product.unitPrice(),
                item.quantity()
            ));
        }

        Order order = Order.create(userId, address, itemInputs);
        orderRepository.save(order);
        publishEvents(order);
        return order.orderId();
    }

    @Transactional
    public void payOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.pay();
        orderRepository.save(order);
        publishEvents(order);
    }

    @Transactional
    public void shipOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.ship();
        orderRepository.save(order);
        publishEvents(order);
    }

    @Transactional
    public void deliverOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.deliver();
        orderRepository.save(order);
        publishEvents(order);
    }

    @Transactional
    public void cancelOrder(String orderId) {
        Order order = findOrderOrThrow(orderId);
        order.cancel();
        orderRepository.save(order);
        publishEvents(order);
    }

    @Transactional(readOnly = true)
    public OrderRepresentation getOrder(String orderId) {
        return OrderRepresentation.from(findOrderOrThrow(orderId));
    }

    /**
     * Stock lives outside the DB transaction (in-memory catalog).
     * Deduct eagerly for strong consistency, then compensate if the TX rolls back.
     */
    private void deductStockWithRollbackCompensation(ProductId productId, int quantity) {
        productCatalog.deductStock(productId, quantity);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        productCatalog.releaseStock(productId, quantity);
                    }
                }
            });
        }
    }

    private Order findOrderOrThrow(String orderId) {
        return orderRepository.findById(OrderId.of(orderId))
            .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private void publishEvents(Order order) {
        List<DomainEvent> events = List.copyOf(order.domainEvents());
        order.clearDomainEvents();
        eventPublisher.publishAll(events);
    }
}
