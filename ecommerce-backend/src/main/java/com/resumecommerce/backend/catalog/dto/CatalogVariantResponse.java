package com.resumecommerce.backend.catalog.dto;

import java.math.BigDecimal;
import java.util.Map;

public record CatalogVariantResponse(
        String variantId,
        String sku,
        String name,
        BigDecimal price,
        String currency,
        boolean enabled,
        Map<String, String> attributes) {
}
