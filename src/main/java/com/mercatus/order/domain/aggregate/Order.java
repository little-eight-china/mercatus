package com.mercatus.order.domain.aggregate;

import com.mercatus.order.domain.entity.OrderItem;
import com.mercatus.order.domain.event.*;
import com.mercatus.order.domain.valueobject.*;

import java.time.Instant;
import java.util.*;

public class Order {

    private final OrderId orderId;
    private OrderStatus status;
    private final UserId userId;
    private Address shippingAddress;
    private Money totalAmount;
    private final Instant createdAt;
    private Instant paidAt;
    private Instant shippedAt;

    private final List<OrderItem> items;
    private final List<DomainEvent> domainEvents;

    public static Order create(UserId userId, Address address, List<OrderItemInput> itemInputs) {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(address, "address must not be null");
        if (itemInputs == null || itemInputs.isEmpty()) {
            throw new IllegalArgumentException("order must contain at least one item");
        }

        Order order = new Order();
        order.orderId = OrderId.generate();
        order.status = OrderStatus.PENDING_PAYMENT;
        order.userId = userId;
        order.shippingAddress = address;
        order.createdAt = Instant.now();
        order.domainEvents = new ArrayList<>();
        order.items = new ArrayList<>();

        for (OrderItemInput input : itemInputs) {
            OrderItem item = new OrderItem(
                OrderItemId.generate(),
                input.productId(),
                input.productName(),
                input.unitPrice(),
                input.quantity()
            );
            order.items.add(item);
        }

        order.totalAmount = order.calculateTotal();
        order.registerEvent(new OrderCreatedEvent(order.orderId, userId, order.totalAmount));

        return order;
    }

    // ========== 业务方法（充血模型核心） ==========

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

    // ========== 内部业务计算 ==========

    private Money calculateTotal() {
        Money total = Money.zero(items.getFirst().unitPrice().currency());
        for (OrderItem item : items) {
            total = total.add(item.subtotal());
        }
        return total;
    }

    // ========== 领域事件管理 ==========

    private void registerEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    public List<DomainEvent> domainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        domainEvents.clear();
    }

    // ========== 访问器（只读） ==========

    public OrderId orderId()         { return orderId; }
    public OrderStatus status()      { return status; }
    public UserId userId()           { return userId; }
    public Address shippingAddress() { return shippingAddress; }
    public Money totalAmount()       { return totalAmount; }
    public Instant createdAt()       { return createdAt; }
    public Instant paidAt()          { return paidAt; }
    public Instant shippedAt()       { return shippedAt; }
    public List<OrderItem> items()   { return Collections.unmodifiableList(items); }

    // ========== 重建用构造器（供 Repository 从持久化重建聚合根） ==========

    Order(OrderId orderId, OrderStatus status, UserId userId,
          Address shippingAddress, Money totalAmount,
          Instant createdAt, Instant paidAt, Instant shippedAt,
          List<OrderItem> items) {
        this.orderId = orderId;
        this.status = status;
        this.userId = userId;
        this.shippingAddress = shippingAddress;
        this.totalAmount = totalAmount;
        this.createdAt = createdAt;
        this.paidAt = paidAt;
        this.shippedAt = shippedAt;
        this.items = new ArrayList<>(items);
        this.domainEvents = new ArrayList<>();
    }

    private Order() {}
}
