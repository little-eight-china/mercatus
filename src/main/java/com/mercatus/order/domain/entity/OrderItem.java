package com.mercatus.order.domain.entity;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderItemId;
import com.mercatus.order.domain.valueobject.ProductId;

import java.util.Objects;

public class OrderItem {

    private final OrderItemId orderItemId;
    private final ProductId productId;
    private final String productName;
    private final Money unitPrice;
    private final int quantity;

    private OrderItem(OrderItemId orderItemId, ProductId productId,
                      String productName, Money unitPrice, int quantity) {
        this.orderItemId = Objects.requireNonNull(orderItemId);
        this.productId = Objects.requireNonNull(productId);
        this.productName = Objects.requireNonNull(productName);
        this.unitPrice = Objects.requireNonNull(unitPrice);
        if (productName.isBlank()) {
            throw new IllegalArgumentException("productName must not be blank");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.quantity = quantity;
    }

    public static OrderItem create(OrderItemId orderItemId, ProductId productId,
                                   String productName, Money unitPrice, int quantity) {
        return new OrderItem(orderItemId, productId, productName, unitPrice, quantity);
    }

    /** Rebuild from persistence — same invariants as create. */
    public static OrderItem reconstitute(OrderItemId orderItemId, ProductId productId,
                                         String productName, Money unitPrice, int quantity) {
        return new OrderItem(orderItemId, productId, productName, unitPrice, quantity);
    }

    public Money subtotal() {
        return unitPrice.multiply(quantity);
    }

    public OrderItemId orderItemId() { return orderItemId; }
    public ProductId productId()     { return productId; }
    public String productName()      { return productName; }
    public Money unitPrice()         { return unitPrice; }
    public int quantity()            { return quantity; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderItem that)) return false;
        return orderItemId.equals(that.orderItemId);
    }

    @Override
    public int hashCode() {
        return orderItemId.hashCode();
    }
}
