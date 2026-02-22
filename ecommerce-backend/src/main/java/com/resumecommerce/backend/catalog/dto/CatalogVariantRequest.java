package com.resumecommerce.backend.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Map;

public record CatalogVariantRequest(
        String variantId,
        @NotBlank @Size(max = 100) String sku,
        @NotBlank @Size(max = 120) String name,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @NotBlank String currency,
        boolean enabled,
        Map<String, String> attributes) {
}
