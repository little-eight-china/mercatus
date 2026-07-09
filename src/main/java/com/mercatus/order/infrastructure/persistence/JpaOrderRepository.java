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

import java.util.ArrayList;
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
        OrderPO po = internal.findByOrderId(order.orderId().value())
            .orElseGet(OrderPO::new);
        apply(order, po);
        OrderPO saved = internal.save(po);
        return toDomain(saved);
    }

    @Override
    public Optional<Order> findById(OrderId orderId) {
        return internal.findByOrderId(orderId.value()).map(this::toDomain);
    }

    @Override
    public List<Order> findByUserId(UserId userId) {
        return internal.findByUserId(userId.value()).stream()
            .map(this::toDomain)
            .toList();
    }

    private void apply(Order order, OrderPO po) {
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
        if (order.version() != null) {
            po.setVersion(order.version());
        }

        List<OrderItemPO> itemPOs = new ArrayList<>();
        for (OrderItem item : order.items()) {
            itemPOs.add(toItemPO(item));
        }
        po.setItems(itemPOs);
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

    private Order toDomain(OrderPO po) {
        List<OrderItem> items = po.getItems().stream()
            .map(item -> toItemDomain(item, po.getCurrency()))
            .toList();

        return Order.reconstitute(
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
            Money.ofYuan(po.getTotalAmount(), po.getCurrency()),
            po.getCreatedAt(),
            po.getPaidAt(),
            po.getShippedAt(),
            po.getVersion(),
            items
        );
    }

    private OrderItem toItemDomain(OrderItemPO po, String currency) {
        return OrderItem.reconstitute(
            OrderItemId.of(po.getOrderItemId()),
            ProductId.of(po.getProductId()),
            po.getProductName(),
            Money.ofYuan(po.getUnitPrice(), currency),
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
