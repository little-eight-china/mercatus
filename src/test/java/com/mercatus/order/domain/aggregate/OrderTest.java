package com.mercatus.order.domain.aggregate;

import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderStatus;
import com.mercatus.order.domain.valueobject.ProductId;
import com.mercatus.order.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    @Test
    void createOrderCalculatesTotalAndRegistersCreatedEvent() {
        Order order = Order.create(
            UserId.of("user-1"),
            new Address("广东省", "深圳市", "南山区", "科技园", "518000"),
            List.of(
                new OrderItemInput(ProductId.of("p1"), "Phone", Money.ofYuan("100.00", "CNY"), 2),
                new OrderItemInput(ProductId.of("p2"), "Case", Money.ofYuan("20.00", "CNY"), 1)
            )
        );

        assertEquals(OrderStatus.PENDING_PAYMENT, order.status());
        assertEquals(Money.ofYuan("220.00", "CNY"), order.totalAmount());
        assertEquals(1, order.domainEvents().size());
    }

    @Test
    void payThenShipThenDeliver() {
        Order order = samplePendingOrder();
        order.pay();
        order.ship();
        order.deliver();
        assertEquals(OrderStatus.DELIVERED, order.status());
    }

    @Test
    void cannotShipBeforePay() {
        Order order = samplePendingOrder();
        assertThrows(IllegalStateException.class, order::ship);
    }

    @Test
    void cancelFromPendingReleasesPathViaEvent() {
        Order order = samplePendingOrder();
        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.status());
        assertEquals(1, order.domainEvents().size());
    }

    private static Order samplePendingOrder() {
        return Order.create(
            UserId.of("user-1"),
            new Address("广东省", "深圳市", null, "科技园", "518000"),
            List.of(new OrderItemInput(ProductId.of("p1"), "Phone", Money.ofYuan("100.00", "CNY"), 1))
        );
    }
}
