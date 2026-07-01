package com.mercatus.order.domain.valueobject;

import java.util.Map;
import java.util.Set;

public enum OrderStatus {

    PENDING_PAYMENT("待支付"),
    PAID("已支付"),
    SHIPPED("已发货"),
    DELIVERED("已送达"),
    CANCELLED("已取消");

    private final String label;

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
        PENDING_PAYMENT, Set.of(PAID, CANCELLED),
        PAID,           Set.of(SHIPPED, CANCELLED),
        SHIPPED,        Set.of(DELIVERED),
        DELIVERED,      Set.of(),
        CANCELLED,      Set.of()
    );

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public OrderStatus transitionTo(OrderStatus target) {
        Set<OrderStatus> allowed = TRANSITIONS.get(this);
        if (allowed == null || !allowed.contains(target)) {
            throw new IllegalStateException(
                "invalid status transition: " + this.label + " -> " + target.label);
        }
        return target;
    }
}
