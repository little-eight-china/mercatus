package com.mercatus.order.infrastructure.persistence;

import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.entity.OrderItem;
import com.mercatus.order.domain.repository.OrderRepository;
import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.OrderItemId;
import com.mercatus.order.domain.valueobject.OrderStatus;
import com.mercatus.order.domain.valueobject.ProductId;
import com.mercatus.order.domain.valueobject.UserId;
import com.mercatus.order.infrastructure.persistence.OrderPO.OrderItemPO;
import com.mercatus.order.infrastructure.persistence.OrderPO.OrderStatusEnum;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaOrderRepository implements OrderRepository {

    private final JpaOrderRepositoryInternal internal;

    public JpaOrderRepository(JpaOrderRepositoryInternal internal) {
        this.internal = internal;
    }

    @Override
    public Order save(Order order) {
        OrderPO po = toPO(order);
        internal.save(po);
        return order;
    }

    @Override
    public Optional<Order> findById(OrderId orderId) {
        return internal.findByOrderId(orderId.value())
            .map(this::toDomain);
    }

    @Override
    public List<Order> findByUserId(UserId userId) {
        return internal.findAll().stream()
            .filter(po -> po.getUserId().equals(userId.value()))
            .map(this::toDomain)
            .toList();
    }

    // ========== Domain → PO ==========

    private OrderPO toPO(Order order) {
        OrderPO po = new OrderPO();
        po.setOrderId(order.orderId().value());
        po.setUserId(order.userId().value());
        po.setStatus(toPOStatus(order.status()));
        po.setProvince(order.shippingAddress().province());
        po.setCity(order.shippingAddress().city());
        po.setDistrict(order.shippingAddress().district());
        po.setDetail(order.shippingAddress().detail());
        po.setPostalCode(order.shippingAddress().postalCode());
        po.setTotalAmount(order.totalAmount().amount());
        po.setCurrency(order.totalAmount().currency());
        po.setCreatedAt(order.createdAt());
        po.setPaidAt(order.paidAt());
        po.setShippedAt(order.shippedAt());

        List<OrderItemPO> itemPOs = order.items().stream()
            .map(this::toItemPO)
            .toList();
        po.setItems(itemPOs);

        return po;
    }

    private OrderItemPO toItemPO(OrderItem item) {
        return new OrderItemPO(
            item.orderItemId().value(),
            item.productId().value(),
            item.productName(),
            item.unitPrice().amount(),
            item.quantity()
        );
    }

    // ========== PO → Domain ==========

    private Order toDomain(OrderPO po) {
        List<OrderItem> items = po.getItems().stream()
            .map(this::toItemDomain)
            .toList();

        return new Order(
            OrderId.of(po.getOrderId()),
            toDomainStatus(po.getStatus()),
            UserId.of(po.getUserId()),
            new Address(
                po.getProvince(),
                po.getCity(),
                po.getDistrict(),
                po.getDetail(),
                po.getPostalCode()
            ),
            new Money(po.getTotalAmount(), po.getCurrency()),
            po.getCreatedAt(),
            po.getPaidAt(),
            po.getShippedAt(),
            items
        );
    }

    private OrderItem toItemDomain(OrderItemPO po) {
        return new OrderItem(
            new OrderItemId(po.getOrderItemId()),
            ProductId.of(po.getProductId()),
            po.getProductName(),
            new Money(po.getUnitPrice(), "CNY"),
            po.getQuantity()
        );
    }

    private OrderStatusEnum toPOStatus(OrderStatus status) {
        return OrderStatusEnum.valueOf(status.name());
    }

    private OrderStatus toDomainStatus(OrderStatusEnum status) {
        return OrderStatus.valueOf(status.name());
    }
}
