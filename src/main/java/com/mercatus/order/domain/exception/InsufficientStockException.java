package com.mercatus.order.domain.exception;

public class InsufficientStockException extends RuntimeException {

    private final String productId;

    public InsufficientStockException(String productId) {
        super("insufficient stock for product: " + productId);
        this.productId = productId;
    }

    public String productId() {
        return productId;
    }
}
