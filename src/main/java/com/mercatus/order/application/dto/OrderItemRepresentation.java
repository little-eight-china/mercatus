package com.mercatus.order.application.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderItemRepresentation(
    String orderItemId,
    String productId,
    String productName,
    BigDecimal unitPrice,
    int quantity,
    BigDecimal subtotal
) {}
