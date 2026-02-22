package com.resumecommerce.backend.cart.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        String variantId,
        String sku,
        String name,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        String currency) {
}
