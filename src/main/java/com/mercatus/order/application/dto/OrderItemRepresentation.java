package com.mercatus.order.application.dto;

import java.math.BigDecimal;

public record OrderItemRepresentation(
    String orderItemId,
    String productId,
    String productName,
    BigDecimal unitPrice,
    int quantity,
    BigDecimal subtotal
) {}
