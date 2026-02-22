package com.resumecommerce.backend.catalog.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CatalogProductResponse(
        String id,
        String slug,
        String name,
        String description,
        String brand,
        boolean active,
        List<String> categories,
        Map<String, String> attributes,
        List<CatalogVariantResponse> variants,
        Instant createdAt,
        Instant updatedAt) {
}
