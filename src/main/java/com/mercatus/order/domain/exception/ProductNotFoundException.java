package com.mercatus.order.domain.exception;

public class ProductNotFoundException extends RuntimeException {

    private final String productId;

    public ProductNotFoundException(String productId) {
        super("product not found: " + productId);
        this.productId = productId;
    }

    public String productId() {
        return productId;
    }
}
