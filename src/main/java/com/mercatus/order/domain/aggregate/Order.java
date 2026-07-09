package com.mercatus.order.domain.aggregate;

import com.mercatus.order.domain.entity.OrderItem;
import com.mercatus.order.domain.event.DomainEvent;
import com.mercatus.order.domain.event.OrderCancelledEvent;
import com.mercatus.order.domain.event.OrderCreatedEvent;
import com.mercatus.order.domain.event.OrderDeliveredEvent;
import com.mercatus.order.domain.event.OrderPaidEvent;
import com.mercatus.order.domain.event.OrderShippedEvent;
import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.OrderItemId;
import com.mercatus.order.domain.valueobject.OrderStatus;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Order {

    private final OrderId orderId;
    private OrderStatus status;
    private final UserId userId;
    private Address shippingAddress;
    private Money totalAmount;
    private final Instant createdAt;
    private Instant paidAt;
    private Instant shippedAt;
    private Long version;

    private final List<OrderItem> items;
    private final List<DomainEvent> domainEvents;

    public static Order create(UserId userId, Address address, List<OrderItemInput> itemInputs) {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(address, "address must not be null");
        if (itemInputs == null || itemInputs.isEmpty()) {
            throw new IllegalArgumentException("order must contain at least one item");
        }

        List<OrderItem> items = new ArrayList<>();
        for (OrderItemInput input : itemInputs) {
            items.add(OrderItem.create(
                OrderItemId.generate(),
                input.productId(),
                input.productName(),
                input.unitPrice(),
                input.quantity()
            ));
        }

        Money total = calculateTotal(items);
        Order order = new Order(
            OrderId.generate(),
            OrderStatus.PENDING_PAYMENT,
            userId,
            address,
            total,
            Instant.now(),
            null,
            null,
            null,
            items,
            new ArrayList<>()
        );
        order.registerEvent(new OrderCreatedEvent(order.orderId, userId, total));
        return order;
    }

    /**
     * Rebuild aggregate from persistence. Does not register domain events.
     */
    public static Order reconstitute(OrderId orderId, OrderStatus status, UserId userId,
                                     Address shippingAddress, Money totalAmount,
                                     Instant createdAt, Instant paidAt, Instant shippedAt,
                                     Long version, List<OrderItem> items) {
        return new Order(
            orderId, status, userId, shippingAddress, totalAmount,
            createdAt, paidAt, shippedAt, version,
            new ArrayList<>(items),
            new ArrayList<>()
        );
    }

    private Order(OrderId orderId, OrderStatus status, UserId userId,
                  Address shippingAddress, Money totalAmount,
                  Instant createdAt, Instant paidAt, Instant shippedAt,
                  Long version, List<OrderItem> items, List<DomainEvent> domainEvents) {
        this.orderId = Objects.requireNonNull(orderId);
        this.status = Objects.requireNonNull(status);
        this.userId = Objects.requireNonNull(userId);
        this.shippingAddress = Objects.requireNonNull(shippingAddress);
        this.totalAmount = Objects.requireNonNull(totalAmount);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.paidAt = paidAt;
        this.shippedAt = shippedAt;
        this.version = version;
        this.items = items;
        this.domainEvents = domainEvents;
    }

    public void pay() {
        this.status = status.transitionTo(OrderStatus.PAID);
        this.paidAt = Instant.now();
        registerEvent(new OrderPaidEvent(orderId, userId, totalAmount));
    }

    public void ship() {
        this.status = status.transitionTo(OrderStatus.SHIPPED);
        this.shippedAt = Instant.now();
        registerEvent(new OrderShippedEvent(orderId, userId, shippingAddress));
    }

    public void deliver() {
        this.status = status.transitionTo(OrderStatus.DELIVERED);
        registerEvent(new OrderDeliveredEvent(orderId, userId));
    }

    public void cancel() {
        this.status = status.transitionTo(OrderStatus.CANCELLED);
        registerEvent(new OrderCancelledEvent(orderId, userId, List.copyOf(items)));
    }

    public void changeShippingAddress(Address newAddress) {
        Objects.requireNonNull(newAddress, "address must not be null");
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("cannot change address after payment");
        }
        this.shippingAddress = newAddress;
    }

    private static Money calculateTotal(List<OrderItem> items) {
        Money total = Money.zero(items.getFirst().unitPrice().currency());
        for (OrderItem item : items) {
            total = total.add(item.subtotal());
        }
        return total;
    }

    private void registerEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    public List<DomainEvent> domainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        domainEvents.clear();
    }

    public OrderId orderId()         { return orderId; }
    public OrderStatus status()      { return status; }
    public UserId userId()           { return userId; }
    public Address shippingAddress() { return shippingAddress; }
    public Money totalAmount()       { return totalAmount; }
    public Instant createdAt()       { return createdAt; }
    public Instant paidAt()          { return paidAt; }
    public Instant shippedAt()       { return shippedAt; }
    public Long version()            { return version; }
    public List<OrderItem> items()   { return Collections.unmodifiableList(items); }
}
