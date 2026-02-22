package com.resumecommerce.backend.orders.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        String variantId,
        String sku,
        String name,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {
}
